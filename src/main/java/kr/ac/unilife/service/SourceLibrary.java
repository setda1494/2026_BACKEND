package kr.ac.unilife.service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;
import java.util.zip.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

/** Immutable, allowlisted build snapshot. Request parameters never become filesystem paths. */
@Service
public class SourceLibrary {
    public record SourceFile(String path,String content,String language,int lines,int bytes,boolean redacted) {}
    private static final String SENSITIVE_FIELD="[\\w.-]*(?:api[_.-]?key|service[_.-]?key|password|secret|token)[\\w.-]*";
    private static final Pattern QUOTED=Pattern.compile("(?i)("+SENSITIVE_FIELD+"[\\\"']?\\s*[:=]\\s*[\\\"'])([^\\\"'\\r\\n]+)([\\\"'])");
    private static final Pattern PROPERTY=Pattern.compile("(?im)^(\\s*"+SENSITIVE_FIELD+"\\s*[:=]\\s*)([^\\r\\n]*)$");
    private static final Pattern QUERY=Pattern.compile("(?i)([?&](?:api[_.-]?key|service[_.-]?key|access[_-]?token|token|password)=)([^&\\s\\\"'<>]+)");
    private final Map<String,SourceFile> files;
    public SourceLibrary() throws IOException {
        Map<String,SourceFile> loaded=new TreeMap<>();int total=0;
        try(var zip=new ZipInputStream(new ClassPathResource("site-sources.zip").getInputStream(),StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while((entry=zip.getNextEntry())!=null) {
                if(entry.isDirectory())continue;
                String name=entry.getName();
                if(!allowed(name)||loaded.size()>=1000)throw new IOException("Unexpected source snapshot entry");
                byte[] bytes=zip.readNBytes(1_048_577);total+=bytes.length;
                if(bytes.length>1_048_576||total>16_777_216)throw new IOException("Source snapshot exceeds limit");
                String original=new String(bytes,StandardCharsets.UTF_8),safe=redact(original);
                if(loaded.put(name,new SourceFile(name,safe,language(name),(int)safe.lines().count(),safe.getBytes(StandardCharsets.UTF_8).length,!safe.equals(original)))!=null)throw new IOException("Duplicate source path");
            }
        }
        files=Collections.unmodifiableMap(loaded);
    }
    public List<SourceFile> search(String query) {
        String term=query==null?"":query.strip().toLowerCase(Locale.ROOT);
        return files.values().stream().filter(f->f.path().toLowerCase(Locale.ROOT).contains(term)).toList();
    }
    public Optional<SourceFile> find(String name) { return Optional.ofNullable(files.get(name)); }
    public int size() { return files.size(); }
    public static boolean allowed(String path) {
        if(path==null||path.contains("\\")||path.startsWith("/")||Arrays.asList(path.split("/")).contains("..")||Arrays.stream(path.split("/")).anyMatch(p->p.startsWith(".")))return false;
        return path.matches("src/(main|test)/java/.+\\.java")
            ||path.matches("src/main/resources/templates/.+\\.mustache")
            ||path.matches("src/main/resources/static/css/.+\\.css")
            ||path.matches("src/main/resources/static/js/.+\\.(js|json|md)")
            ||path.matches("src/main/resources/application[^/]*\\.properties")
            ||path.equals("src/main/resources/university-catalog.csv")
            ||path.matches("src/test/js/.+\\.cjs")||path.matches("src/test/python/.+\\.py")
            ||path.matches("scripts/[^/]+\\.(py|sh|gradle|cjs)")
            ||Set.of("build.gradle","settings.gradle","gradle.properties","gradlew","gradlew.bat","gradle/wrapper/gradle-wrapper.properties").contains(path);
    }
    static String redact(String text) {
        String safe=mask(QUOTED,text,true);safe=mask(PROPERTY,safe,false);safe=mask(QUERY,safe,false);
        safe=safe.replaceAll("(?i)(Bearer\\s+)[A-Za-z0-9._~+/=-]{12,}","$1[REDACTED]");
        return safe.replaceAll("(?s)-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----.*?-----END (?:RSA |EC |OPENSSH )?PRIVATE KEY-----","[PRIVATE KEY REDACTED]");
    }
    private static String mask(Pattern pattern,String text,boolean closingQuote) {
        Matcher matcher=pattern.matcher(text);StringBuffer result=new StringBuffer();
        while(matcher.find()) {
            String value=matcher.group(2);
            String replacement=value.isBlank()||safeReference(value,0)?matcher.group():matcher.group(1)+"[REDACTED]"+(closingQuote?matcher.group(3):"");
            matcher.appendReplacement(result,Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);return result.toString();
    }
    private static boolean safeReference(String value,int depth) {
        if(depth>16||!value.startsWith("${")||!value.endsWith("}"))return false;
        String inside=value.substring(2,value.length()-1);int colon=inside.indexOf(':');
        String name=colon<0?inside:inside.substring(0,colon);
        if(!name.matches("[\\w.-]+"))return false;
        return colon<0||inside.substring(colon+1).isEmpty()||safeReference(inside.substring(colon+1),depth+1);
    }
    private static String language(String name) {
        if(name.endsWith(".java"))return "Java";if(name.endsWith(".mustache"))return "Mustache";
        if(name.endsWith(".css"))return "CSS";if(name.endsWith(".js")||name.endsWith(".cjs"))return "JavaScript";
        if(name.endsWith(".py"))return "Python";if(name.endsWith(".gradle"))return "Gradle";
        if(name.endsWith(".properties"))return "Properties";if(name.endsWith(".json"))return "JSON";
        return "Text";
    }
}
