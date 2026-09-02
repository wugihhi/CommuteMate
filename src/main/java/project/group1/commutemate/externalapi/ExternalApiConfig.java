package project.group1.commutemate.externalapi;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.github.benmanes.caffeine.cache.Caffeine;

/** Infrastructure shared by the third-party dashboard integrations. */
@Configuration
public class ExternalApiConfig {

    /**
     * Blocking RestClient calls run on virtual threads so the two independent
     * TransLink feeds can be requested concurrently without consuming a fixed
     * servlet/container thread pool.
     */
    @Bean(name = "externalApiExecutor", destroyMethod = "shutdown")
    public ExecutorService externalApiExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }

    /**
     * Different data deserves different freshness: transit changes quickly,
     * while current weather is useful for much longer.
     */
    @Bean
    public CacheManager cacheManager(
            @Value("${app.external-api.cache.transit-ttl:45s}") Duration transitTtl,
            @Value("${app.external-api.cache.weather-ttl:10m}") Duration weatherTtl) {
        SimpleCacheManager manager = new SimpleCacheManager();
        manager.setCaches(List.of(
                caffeineCache("transit", transitTtl),
                caffeineCache("weather", weatherTtl)));
        return manager;
    }

    private CaffeineCache caffeineCache(String name, Duration ttl) {
        return new CaffeineCache(name, Caffeine.newBuilder()
                .maximumSize(32)
                .expireAfterWrite(ttl)
                .build());
    }
}
