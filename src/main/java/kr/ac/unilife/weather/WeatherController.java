package kr.ac.unilife.weather;

import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class WeatherController {
    private final WeatherService weather;
    public WeatherController(WeatherService weather) { this.weather=weather; }
    @GetMapping("/weather") String weather(Principal principal,Model model) {
        model.addAttribute("pageTitle","학교 지역 날씨");
        model.addAttribute("weather",weather.view(principal.getName()));
        return "weather";
    }
}
