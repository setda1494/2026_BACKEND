package kr.ac.unilife.weather;

import com.fasterxml.jackson.databind.*;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.Flow;
import org.springframework.stereotype.Component;

@Component
public class WeatherClient {
    private final ObjectMapper mapper;
    private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NEVER).build();
    public WeatherClient(ObjectMapper mapper) { this.mapper=mapper; }
    JsonNode fetch(WeatherRegion region) throws Exception {
        URI uri=URI.create("https://api.open-meteo.com/v1/forecast?latitude="+region.latitude()+"&longitude="+region.longitude()
            +"&current=temperature_2m,weather_code&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max"
            +"&timezone=Asia%2FSeoul&forecast_days=7&models=best_match");
        var request=HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(8)).header("Accept","application/json").GET().build();
        var future=http.sendAsync(request, info -> new LimitedBody());
        try {
            var response=future.get(8,TimeUnit.SECONDS);
            if(response.statusCode()!=200) throw new IOException("Weather response unavailable");
            return mapper.readTree(response.body());
        } catch(InterruptedException e) { Thread.currentThread().interrupt(); throw e; }
        finally { if(!future.isDone()) future.cancel(true); }
    }
    private static final class LimitedBody implements HttpResponse.BodySubscriber<byte[]> {
        private final HttpResponse.BodySubscriber<byte[]> delegate=HttpResponse.BodySubscribers.ofByteArray();
        private Flow.Subscription subscription;
        private long bytes;
        public CompletionStage<byte[]> getBody() { return delegate.getBody(); }
        public void onSubscribe(Flow.Subscription s) { subscription=s; delegate.onSubscribe(s); }
        public void onNext(List<ByteBuffer> chunks) {
            for(var chunk:chunks) bytes+=chunk.remaining();
            if(bytes>1_048_576) { subscription.cancel(); delegate.onError(new IOException("Weather response too large")); }
            else delegate.onNext(chunks);
        }
        public void onError(Throwable error) { delegate.onError(error); }
        public void onComplete() { delegate.onComplete(); }
    }
}
