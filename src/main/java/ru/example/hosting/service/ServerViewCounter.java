package ru.example.hosting.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Service
public class ServerViewCounter {
    private static final Logger log = LoggerFactory.getLogger(ServerViewCounter.class);
    private static final Duration WINDOW = Duration.ofHours(24);
    private static final DefaultRedisScript<Long> INCREMENT = new DefaultRedisScript<>("""
            local count = redis.call('INCR', KEYS[1])
            redis.call('EXPIRE', KEYS[1], ARGV[1], 'NX')
            return count
            """, Long.class);

    private final StringRedisTemplate redis;

    public ServerViewCounter(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public Optional<Long> recordView(long serverId) {
        try {
            return Optional.ofNullable(redis.execute(INCREMENT, List.of("server:views:" + serverId),
                    Long.toString(WINDOW.toSeconds())));
        } catch (DataAccessException ex) {
            log.warn("Не удалось записать просмотр сервера {} в Redis", serverId, ex);
            return Optional.empty();
        }
    }
}
