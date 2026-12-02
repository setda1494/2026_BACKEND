package kr.ac.unilife.calendar;

import java.io.ByteArrayOutputStream;
import java.net.*;
import java.net.http.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.Flow;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import org.springframework.stereotype.Component;

/** Fixed public read endpoints only; never accepts a URL from a user or the database. */
@Component
public class OfficialSourceClient {
    private static final Set<String> URLS = Set.of(
        "https://www.dongyang.ac.kr/robots.txt",
        "https://www.dongyang.ac.kr/dongyang/71/subview.do",
        "https://www.dongyang.ac.kr/haksaSchdule/dongyang/yearSchdul.do",
        "https://www.yonsei.ac.kr/robots.txt",
        "https://www.yonsei.ac.kr/sc/272/subview.do",
        "https://www.yonsei.ac.kr/schdulMng/sc/28/yearSchdul.do",
        "https://registrar.korea.ac.kr/robots.txt",
        "https://registrar.korea.ac.kr/eduinfo/affairs/schedule.do",
        "https://www.snu.ac.kr/robots.txt",
        "https://www.snu.ac.kr/academics/resources/calendar");
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8))
        .followRedirects(HttpClient.Redirect.NEVER).build();

    private record Cached(String body, long expiresAt) {}
    private final Map<String, Cached> cache = new HashMap<>();

    public boolean validatePolicy(UniversityCalendarProvider.SourceMetadata source) throws Exception {
        requireAllowed(source.sourceUrl()); requireAllowed(source.fetchUrl()); requireAllowed(source.robotsUrl());
        if (!source.sourceUrl().getHost().equals(source.fetchUrl().getHost())
            || !source.sourceUrl().getHost().equals(source.robotsUrl().getHost()))
            throw new IllegalArgumentException("Official source hosts do not match");
        return robotsAllow(request(source.robotsUrl(), null), source.fetchUrl().getPath());
    }

    static void requireAllowed(URI uri) {
        if (uri == null) throw new IllegalArgumentException("Unverified official source URL");
        if (URLS.contains(uri.toString())) return;
        String value=uri.toString();
        Matcher korea=Pattern.compile("https://registrar\\.korea\\.ac\\.kr/eduinfo/affairs/schedule\\.do\\?cYear=([0-9]{4})&hakGi=[12]&srCategoryId1=[0-9]{1,9}").matcher(value);
        Matcher snu=Pattern.compile("https://www\\.snu\\.ac\\.kr/academics/resources/calendar\\?year=([0-9]{4})").matcher(value);
        Matcher match=korea.matches()?korea:snu.matches()?snu:null;
        if(match==null||Integer.parseInt(match.group(1))<2000||Integer.parseInt(match.group(1))>2100)
            throw new IllegalArgumentException("Unverified official source URL");
    }

    public String fetchPage(UniversityCalendarProvider.SourceMetadata source,URI page) throws Exception {
        requireAllowed(page);
        if(!source.fetchUrl().getHost().equals(page.getHost())||!source.fetchUrl().getPath().equals(page.getPath()))
            throw new IllegalArgumentException("Official page does not match provider");
        if(!validatePolicy(source))throw new IllegalStateException("Official source robots policy does not allow collection");
        return request(page,null);
    }

    public String fetchYear(UniversityCalendarProvider.SourceMetadata source, int year) throws Exception {
        if (year < 2000 || year > 2100) throw new IllegalArgumentException("Unsupported source year");
        if (!validatePolicy(source))
            throw new IllegalStateException("Official source robots policy does not allow collection");
        return request(source.fetchUrl(), "kind=&year=" + year);
    }

    private synchronized String request(URI uri, String body) throws Exception {
        requireAllowed(uri);
        String key = uri + "|" + body;
        Cached cached = cache.get(key);
        if (cached != null && cached.expiresAt() > System.currentTimeMillis()) return cached.body();
        for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
            byte[] raw = address.getAddress();
            if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress()
                || (raw.length == 4 && ((raw[0] & 255) == 0 || (raw[0] & 255) >= 224
                    || ((raw[0] & 255) == 100 && (raw[1] & 255) >= 64 && (raw[1] & 255) <= 127)))
                || (raw.length == 16 && (raw[0] & 0xfe) == 0xfc))
                throw new IllegalStateException("Non-public official source address");
        }
        HttpRequest.Builder request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(20))
            .header("User-Agent", "UniversityLifeCalendar/1.0")
            .header("Accept", uri.getPath().equals("/robots.txt") ? "text/plain" : "text/html");
        if (body != null) request.header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(body));
        CompletableFuture<HttpResponse<byte[]>> future = client.sendAsync(request.build(), info -> new LimitedBody());
        HttpResponse<byte[]> response;
        try { response = future.get(20, TimeUnit.SECONDS); }
        catch (Exception error) { future.cancel(true); throw error; }
        if (response.statusCode() != 200) throw new IllegalStateException("Official source HTTP " + response.statusCode());
        String contentType = response.headers().firstValue("Content-Type").orElse("").toLowerCase(Locale.ROOT);
        if (!(contentType.contains(uri.getPath().equals("/robots.txt") ? "text/plain" : "text/html")))
            throw new IllegalStateException("Unexpected official source content type");
        String result = new String(response.body(), StandardCharsets.UTF_8);
        cache.entrySet().removeIf(entry -> entry.getValue().expiresAt() <= System.currentTimeMillis());
        if (cache.size() >= 64) cache.clear();
        cache.put(key, new Cached(result, System.currentTimeMillis() + Duration.ofMinutes(15).toMillis()));
        return result;
    }

    private record Rule(String path, boolean allow) {}
    private record Group(List<String> agents, List<Rule> rules) {}
    static boolean robotsAllow(String text, String path) {
        if (text == null || text.isBlank() || text.toLowerCase(Locale.ROOT).contains("<html")) return false;
        List<Group> groups = new ArrayList<>();
        List<String> agents = new ArrayList<>(); List<Rule> rules = new ArrayList<>();
        for (String raw : text.split("\\R")) {
            String line = raw.split("#", 2)[0].trim();
            int colon = line.indexOf(':'); if (colon < 0) continue;
            String key = line.substring(0, colon).trim().toLowerCase(Locale.ROOT);
            String value = line.substring(colon + 1).trim();
            if (key.equals("user-agent")) {
                if (!rules.isEmpty()) { groups.add(new Group(agents, rules)); agents = new ArrayList<>(); rules = new ArrayList<>(); }
                agents.add(value.toLowerCase(Locale.ROOT));
            } else if (key.equals("allow") || key.equals("disallow")) {
                rules.add(new Rule(value, key.equals("allow")));
            }
        }
        if (!agents.isEmpty()) groups.add(new Group(agents, rules));
        if (groups.isEmpty()) return false;
        int specificity = -1;
        for (Group group : groups) for (String agent : group.agents())
            if (agent.equals("*") || "universitylifecalendar".contains(agent))
                specificity = Math.max(specificity, agent.equals("*") ? 0 : agent.length());
        int longest = -1; boolean allowed = true;
        for (Group group : groups) {
            final int selected = specificity;
            if (group.agents().stream().noneMatch(agent -> (agent.equals("*") ? 0 : agent.length()) == selected
                && (agent.equals("*") || "universitylifecalendar".contains(agent)))) continue;
            for (Rule rule : group.rules()) {
                if (rule.path().isEmpty()) continue;
                boolean anchored = rule.path().endsWith("$");
                String value = anchored ? rule.path().substring(0, rule.path().length() - 1) : rule.path();
                String regex = "^" + Pattern.quote(value).replace("*", "\\E.*\\Q") + (anchored ? "$" : "");
                if (Pattern.compile(regex).matcher(path).find()) {
                    int length = value.replace("*", "").length();
                    if (length > longest || (length == longest && rule.allow())) { longest = length; allowed = rule.allow(); }
                }
            }
        }
        return allowed;
    }

    private static final class LimitedBody implements HttpResponse.BodySubscriber<byte[]> {
        private final CompletableFuture<byte[]> result = new CompletableFuture<>();
        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        private Flow.Subscription subscription;
        public CompletionStage<byte[]> getBody() { return result; }
        public void onSubscribe(Flow.Subscription value) { subscription = value; value.request(1); }
        public void onNext(List<ByteBuffer> buffers) {
            for (ByteBuffer buffer : buffers) {
                if ((long)bytes.size() + buffer.remaining() > 2_000_000) {
                    subscription.cancel(); result.completeExceptionally(new IllegalStateException("Official source exceeds 2MB")); return;
                }
                byte[] next = new byte[buffer.remaining()]; buffer.get(next); bytes.writeBytes(next);
            }
            subscription.request(1);
        }
        public void onError(Throwable error) { result.completeExceptionally(error); }
        public void onComplete() { result.complete(bytes.toByteArray()); }
    }
}
