package ru.example.hosting.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import ru.example.hosting.dto.Views.DataCenterView;

import java.time.Duration;
import java.util.List;

@Configuration
@EnableCaching
public class CacheConfig {
    @Bean
    RedisCacheManagerBuilderCustomizer dataCenterCache(ObjectMapper mapper) {
        var type = mapper.getTypeFactory().constructCollectionType(List.class, DataCenterView.class);
        var serializer = new Jackson2JsonRedisSerializer<List<DataCenterView>>(mapper, type);
        var config = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofSeconds(60))
                .serializeValuesWith(SerializationPair.fromSerializer(serializer));
        return builder -> builder.transactionAware().withCacheConfiguration("dataCenters", config);
    }
}
