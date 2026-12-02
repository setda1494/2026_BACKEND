package kr.ac.unilife.service;

import org.junit.jupiter.api.Test;
import java.io.*;
import static org.assertj.core.api.Assertions.*;

class UniversityCatalogCsvTest {
    @Test void readsQuotedCommasEscapesNewlinesAndEmptyColumns() throws Exception {
        var reader=new PushbackReader(new StringReader("\"학교, 이름\",\"캠퍼스 \"\"A\"\"\",,\"주소\n둘째 줄\"\r\n다음,행,\n"),1);
        assertThat(UniversityCatalogService.readCsvRow(reader)).containsExactly("학교, 이름","캠퍼스 \"A\"","","주소\n둘째 줄");
        assertThat(UniversityCatalogService.readCsvRow(reader)).containsExactly("다음","행","");
        assertThat(UniversityCatalogService.readCsvRow(reader)).isNull();
    }
    @Test void rejectsMalformedQuotedCatalog() {
        assertThatThrownBy(() -> UniversityCatalogService.readCsvRow(new PushbackReader(new StringReader("\"미완료"),1))).isInstanceOf(IOException.class);
        assertThatThrownBy(() -> UniversityCatalogService.readCsvRow(new PushbackReader(new StringReader("\"완료\"나머지"),1))).isInstanceOf(IOException.class);
    }
}
