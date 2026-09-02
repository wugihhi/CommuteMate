package project.group1.commutemate.externalapi;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.lang.reflect.Method;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.cache.annotation.Cacheable;

import project.group1.commutemate.transit.TransitService;
import project.group1.commutemate.weather.WeatherService;

class ExternalApiCachingContractTest {

    @Test
    void transitAndWeatherUseSeparateCaches() throws Exception {
        assertCacheName(TransitService.class.getMethod("getTransitInfo"), "transit");
        assertCacheName(WeatherService.class.getMethod("getCurrentWeather"), "weather");
    }

    @Test
    void cacheManagerExposesBothExternalApiCaches() {
        SimpleCacheManager manager = (SimpleCacheManager) new ExternalApiConfig()
                .cacheManager(Duration.ofSeconds(45), Duration.ofMinutes(10));
        manager.afterPropertiesSet();

        assertNotNull(manager.getCache("transit"));
        assertNotNull(manager.getCache("weather"));
    }

    private void assertCacheName(Method method, String expected) {
        Cacheable cacheable = method.getAnnotation(Cacheable.class);
        assertNotNull(cacheable, method + " should be cacheable");
        assertArrayEquals(new String[] { expected }, cacheable.cacheNames());
    }
}
