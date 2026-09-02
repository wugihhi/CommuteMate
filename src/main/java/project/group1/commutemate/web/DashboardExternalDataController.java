package project.group1.commutemate.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import project.group1.commutemate.transit.TransitInfo;
import project.group1.commutemate.transit.TransitService;
import project.group1.commutemate.weather.Weather;
import project.group1.commutemate.weather.WeatherService;

/**
 * Small JSON endpoints for dashboard data that comes from third parties.
 *
 * <p>The HTML dashboard intentionally does not call these services. The browser
 * requests them after first paint, so a slow TransLink/Open-Meteo response can
 * never hold the whole dashboard open.</p>
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardExternalDataController {

    private final TransitService transitService;
    private final WeatherService weatherService;

    public DashboardExternalDataController(TransitService transitService,
                                           WeatherService weatherService) {
        this.transitService = transitService;
        this.weatherService = weatherService;
    }

    @GetMapping("/transit")
    public TransitInfo transit() {
        return transitService.getTransitInfo();
    }

    @GetMapping("/weather")
    public WeatherPayload weather() {
        return weatherService.getCurrentWeather()
                .map(weather -> new WeatherPayload(true, weather))
                .orElseGet(() -> new WeatherPayload(false, null));
    }

    public record WeatherPayload(boolean available, Weather weather) {
    }
}
