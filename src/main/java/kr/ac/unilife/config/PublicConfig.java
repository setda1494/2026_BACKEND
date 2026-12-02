package kr.ac.unilife.config;
import java.net.URI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
@Configuration
@Profile("public")
public class PublicConfig {
    public PublicConfig(@Value("${app.public-url}") String url) {
        if(!"https".equals(URI.create(url).getScheme())) throw new IllegalArgumentException("public 프로필에는 HTTPS PUBLIC_URL이 필요합니다.");
    }
}
