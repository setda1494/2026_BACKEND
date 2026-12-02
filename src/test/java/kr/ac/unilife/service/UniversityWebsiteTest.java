package kr.ac.unilife.service;

import kr.ac.unilife.domain.University;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class UniversityWebsiteTest {
    @Test void officialLinkRequiresHttpsHostAndNoCredentials() {
        for(String url:new String[]{"","javascript:alert(1)","http://www.snu.ac.kr","https://user:pass@www.snu.ac.kr","https:///missing-host","https://bad host"}) {
            assertThat(school(url).getHasOfficialWebsite()).as(url).isFalse();
        }
        assertThat(school("https://www.snu.ac.kr/").getHasOfficialWebsite()).isTrue();
    }
    private University school(String url) { return new University("test",null,"학교","본교","서울",url,null); }
}
