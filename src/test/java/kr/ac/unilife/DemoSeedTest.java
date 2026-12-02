package kr.ac.unilife;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.assertj.core.api.Assertions.assertThat;
@SpringBootTest(properties={"spring.profiles.active=demo", "spring.datasource.url=jdbc:h2:mem:demo-test;DB_CLOSE_DELAY=-1", "spring.jpa.hibernate.ddl-auto=create-drop", "app.demo-password=TestOnlyDemo42!"})
class DemoSeedTest {
    @Autowired JdbcTemplate db;
    @Test void demoProfileCreatesTwoUsersAndUsableRelatedSamples() {
        assertThat(db.queryForObject("select count(*) from app_user",Integer.class)).isEqualTo(2);
        assertThat(db.queryForObject("select count(distinct kind) from work_item",Integer.class)).isEqualTo(4);
        assertThat(db.queryForObject("select count(*) from team_member",Integer.class)).isEqualTo(2);
        assertThat(db.queryForObject("select count(*) from team_task where assignee_id is not null",Integer.class)).isEqualTo(3);
    }
}
