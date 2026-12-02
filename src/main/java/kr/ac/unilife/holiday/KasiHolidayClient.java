package kr.ac.unilife.holiday;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;
import org.xml.sax.SAXParseException;
import org.xml.sax.helpers.DefaultHandler;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.Flow;

/** Fixed public-data host only; never attach URLs, response bodies or causes to failures. */
@Component
public class KasiHolidayClient {
    static final int MAX_BYTES = 1_048_576, PAGE_SIZE = 100, MAX_PAGES = 20;
    private static final String BASE = "https://apis.data.go.kr/B090041/openapi/service/SpcdeInfoService/";
    private final ObjectMapper mapper;
    private final String serviceKey;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8))
            .followRedirects(HttpClient.Redirect.NEVER).build();
    public enum Kind {
        REST("getRestDeInfo", "공휴일"), NATIONAL("getHoliDeInfo", "국경일"), ANNIVERSARY("getAnniversaryInfo", "기념일");
        private final String operation, label;
        Kind(String operation, String label) { this.operation = operation; this.label = label; }
        public String operation() { return operation; }
    }
    public record Item(String title, LocalDate date, boolean holiday, String kind) {}
    record Page(int total, List<Item> items) {}
    public static final class HolidayFetchException extends RuntimeException {
        public HolidayFetchException() { super("특일정보 응답 검증 실패"); }
    }
    public KasiHolidayClient(ObjectMapper mapper, @Value("${app.holidays.service-key:${KASI_SERVICE_KEY:}}") String serviceKey) {
        this.mapper = mapper; this.serviceKey = serviceKey == null ? "" : serviceKey.trim();
    }
    public boolean configured() { return !serviceKey.isBlank(); }
    public List<Item> fetchYear(int year) {
        if (year < 1900 || year > 2100 || !configured()) throw new HolidayFetchException();
        var result = new ArrayList<Item>();
        for (Kind kind : Kind.values()) {
            int expected = -1, received = 0;
            Set<String> identities = new HashSet<>();
            for (int pageNumber = 1; pageNumber <= MAX_PAGES; pageNumber++) {
                Page page = parse(request(kind, year, pageNumber), year, kind, pageNumber);
                if (expected < 0) expected = page.total();
                if (page.total() != expected || page.items().size() != Math.min(PAGE_SIZE, expected - received)) throw new HolidayFetchException();
                // Count metadata alone cannot detect a server repeating a page or row.
                for (Item item : page.items()) if (!identities.add(item.date() + "\n" + item.title())) throw new HolidayFetchException();
                received += page.items().size(); result.addAll(page.items());
                if (received == expected) break;
                if (pageNumber == MAX_PAGES) throw new HolidayFetchException();
            }
        }
        return List.copyOf(result);
    }
    byte[] request(Kind kind, int year, int page) {
        CompletableFuture<HttpResponse<byte[]>> pending = null;
        try {
            // The portal offers raw and percent-encoded keys; encode exactly once.
            String raw = serviceKey.contains("%") ? URLDecoder.decode(serviceKey, StandardCharsets.UTF_8) : serviceKey;
            String key = URLEncoder.encode(raw, StandardCharsets.UTF_8);
            URI uri = URI.create(BASE + kind.operation + "?serviceKey=" + key + "&solYear=" + year + "&numOfRows=" + PAGE_SIZE + "&pageNo=" + page);
            var request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(8)).header("Accept", "application/xml, application/json").GET().build();
            pending = http.sendAsync(request, ignored -> new LimitedBody());
            var response = pending.get(8, TimeUnit.SECONDS);
            if (response.statusCode() != 200) throw new HolidayFetchException();
            return response.body();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); throw new HolidayFetchException();
        } catch (Exception e) {
            throw new HolidayFetchException();
        } finally {
            if (pending != null && !pending.isDone()) pending.cancel(true);
        }
    }
    Page parse(byte[] bytes, int year, Kind kind, int requestedPage) {
        try {
            if (bytes.length == 0 || bytes.length > MAX_BYTES) throw new HolidayFetchException();
            String content = new String(bytes, StandardCharsets.UTF_8).strip();
            if (content.startsWith("\uFEFF")) content = content.substring(1).strip();
            JsonNode response;
            if (content.startsWith("<")) response = xml(bytes);
            else {
                try (var parser = mapper.createParser(content)) {
                    response = mapper.readTree(parser);
                    if (parser.nextToken() != null) throw new HolidayFetchException();
                }
                response = response.path("response");
            }
            if (!"00".equals(response.path("header").path("resultCode").asText())) throw new HolidayFetchException();
            JsonNode body = response.path("body");
            int total = integer(body, "totalCount"), page = integer(body, "pageNo"), rows = integer(body, "numOfRows");
            if (page != requestedPage || rows != PAGE_SIZE || total < 0 || total > PAGE_SIZE * MAX_PAGES) throw new HolidayFetchException();
            JsonNode items = body.path("items").path("item");
            List<JsonNode> nodes = new ArrayList<>();
            if (items.isArray()) items.forEach(nodes::add);
            else if (items.isObject()) nodes.add(items);
            else if (!items.isMissingNode() && !items.isNull()) throw new HolidayFetchException();
            // Missing items are only valid for an explicitly empty result.
            if (total > 0 && nodes.isEmpty() || nodes.size() > PAGE_SIZE) throw new HolidayFetchException();
            var parsed = new ArrayList<Item>();
            for (JsonNode item : nodes) {
                String name = required(item, "dateName").strip();
                String holiday = required(item, "isHoliday"), date = required(item, "locdate");
                if (name.isEmpty() || name.length() > 200 || name.codePoints().anyMatch(Character::isISOControl)
                        || !Set.of("Y", "N").contains(holiday) || !date.matches("[0-9]{8}")) throw new HolidayFetchException();
                LocalDate day = LocalDate.parse(date, DateTimeFormatter.BASIC_ISO_DATE.withResolverStyle(ResolverStyle.STRICT));
                if (day.getYear() != year) throw new HolidayFetchException();
                parsed.add(new Item(name, day, "Y".equals(holiday), kind.label));
            }
            return new Page(total, List.copyOf(parsed));
        } catch (Exception e) { throw new HolidayFetchException(); }
    }
    private String required(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (!value.isTextual() && !value.isIntegralNumber()) throw new HolidayFetchException();
        return value.asText();
    }
    private int integer(JsonNode node, String field) {
        String value = required(node, field);
        if (!value.matches("[0-9]{1,6}")) throw new HolidayFetchException();
        return Integer.parseInt(value);
    }
    private JsonNode xml(byte[] bytes) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, ""); factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        factory.setXIncludeAware(false); factory.setExpandEntityReferences(false);
        var builder = factory.newDocumentBuilder();
        builder.setErrorHandler(new DefaultHandler() {
            @Override public void error(SAXParseException e) throws SAXParseException { throw e; }
            @Override public void fatalError(SAXParseException e) throws SAXParseException { throw e; }
        });
        Element root = builder.parse(new ByteArrayInputStream(bytes)).getDocumentElement();
        if (!"response".equals(root.getTagName())) throw new HolidayFetchException();
        ObjectNode response = mapper.createObjectNode();
        response.putObject("header").put("resultCode", child(child(root, "header"), "resultCode").getTextContent());
        Element body = child(root, "body"); var output = response.putObject("body");
        for (String name : List.of("totalCount", "pageNo", "numOfRows")) output.put(name, child(body, name).getTextContent().trim());
        var array = output.putObject("items").putArray("item");
        Element items = optionalChild(body, "items");
        if (items != null) for (var current = items.getFirstChild(); current != null; current = current.getNextSibling()) {
            if (!(current instanceof Element item)) continue;
            if (!"item".equals(item.getTagName())) throw new HolidayFetchException();
            var entry = array.addObject();
            for (String name : List.of("dateName", "locdate", "isHoliday")) entry.put(name, child(item, name).getTextContent().trim());
        }
        return response;
    }
    private Element child(Element parent, String name) {
        Element result = optionalChild(parent, name);
        if (result == null) throw new HolidayFetchException();
        return result;
    }
    private Element optionalChild(Element parent, String name) {
        Element result = null;
        for (var current = parent.getFirstChild(); current != null; current = current.getNextSibling()) {
            if (current instanceof Element element && name.equals(element.getTagName())) {
                if (result != null) throw new HolidayFetchException();
                result = element;
            }
        }
        return result;
    }
    private static final class LimitedBody implements HttpResponse.BodySubscriber<byte[]> {
        private final CompletableFuture<byte[]> body = new CompletableFuture<>();
        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        private Flow.Subscription subscription;
        public CompletionStage<byte[]> getBody() { return body; }
        public void onSubscribe(Flow.Subscription subscription) { this.subscription = subscription; subscription.request(1); }
        public void onNext(List<ByteBuffer> buffers) {
            for (ByteBuffer buffer : buffers) {
                if (buffer.remaining() > MAX_BYTES - bytes.size()) { subscription.cancel(); body.completeExceptionally(new HolidayFetchException()); return; }
                byte[] part = new byte[buffer.remaining()]; buffer.get(part); bytes.writeBytes(part);
            }
            subscription.request(1);
        }
        public void onError(Throwable failure) { body.completeExceptionally(new HolidayFetchException()); }
        public void onComplete() { body.complete(bytes.toByteArray()); }
    }
}
