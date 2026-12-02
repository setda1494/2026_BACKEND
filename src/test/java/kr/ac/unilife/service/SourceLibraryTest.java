package kr.ac.unilife.service;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class SourceLibraryTest {
    @Test void deployedSnapshotContainsRealApplicationAndViewerSources() throws Exception {
        var library=new SourceLibrary();
        assertThat(library.find("src/main/java/kr/ac/unilife/UniversityLifeApplication.java").orElseThrow().content()).contains("SpringApplication.run");
        assertThat(library.find("src/main/java/kr/ac/unilife/service/SourceLibrary.java")).isPresent();
        assertThat(library.search("calendar")).isNotEmpty().allMatch(f->f.path().toLowerCase().contains("calendar"));
    }
    @Test void privateRuntimeAndTraversalPathsAreNeverInSourceList() throws Exception {
        var library=new SourceLibrary();
        for(String path:new String[]{".runtime/kasi-key",".runtime/mail.json",".env","data/unilife.mv.db","output/http-smoke.json","../build.gradle","src/main/java/../../.runtime/kasi-key"})
            assertThat(library.find(path)).isEmpty();
        assertThat(library.search("")).allMatch(f->SourceLibrary.allowed(f.path()));
    }
    @Test void literalCredentialsAreMaskedWhileEnvironmentNamesRemainReadable() {
        String source="KASI_SERVICE_KEY=private-kasi-example\nSMTP_PASSWORD=private-mail-example\nString apiKey = \"private-inline-example\";\n{\"token\":\"private-json-example\"}\nhttps://api.example.test/?serviceKey=private-url-example&year=2026\nspring.mail.password=${SMTP_PASSWORD:}\n";
        String safe=SourceLibrary.redact(source);
        assertThat(safe).doesNotContain("private-kasi-example","private-mail-example","private-inline-example","private-json-example","private-url-example")
            .contains("KASI_SERVICE_KEY","${SMTP_PASSWORD:}","year=2026");
    }
    @Test void environmentPlaceholderCannotHideLiteralFallbackOrSuffix() {
        String safe=SourceLibrary.redact("api.key=${API_KEY:private-fallback-example}\npassword=${PASSWORD}private-suffix-example\nserviceKey=${OUTER:${INNER:}}\n");
        assertThat(safe).doesNotContain("private-fallback-example","private-suffix-example").contains("${OUTER:${INNER:}}");
    }
}
