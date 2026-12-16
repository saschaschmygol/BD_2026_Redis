package ru.example.hosting.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations.TypedTuple;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.server.ResponseStatusException;
import ru.example.hosting.model.Server;
import ru.example.hosting.repository.ServerRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ServerRanking {
    public record ScoreChanged(long serverId) {}
    public record Entry(long rank, long serverId, String hostname, long rentalCount) {}

    private static final String KEY = "ranking:server-rentals";
    private static final Logger log = LoggerFactory.getLogger(ServerRanking.class);
    private final StringRedisTemplate redis;
    private final ServerRepository servers;
    private final JdbcTemplate jdbc;
    private boolean needsRebuild = true;

    public ServerRanking(StringRedisTemplate redis, ServerRepository servers, JdbcTemplate jdbc) {
        this.redis = redis;
        this.servers = servers;
        this.jdbc = jdbc;
    }

    @EventListener(ApplicationReadyEvent.class)
    public synchronized void rebuild() {
        var scores = servers.countRentalsByServer().stream()
                .map(row -> TypedTuple.of(row[0].toString(), ((Number) row[2]).doubleValue()))
                .collect(Collectors.toSet());
        redis.delete(KEY);
        if (!scores.isEmpty()) {
            redis.opsForZSet().add(KEY, scores);
        }
        needsRebuild = false;
    }

    private synchronized boolean rebuildIfMissing() {
        if (needsRebuild || !Boolean.TRUE.equals(redis.hasKey(KEY))) {
            rebuild();
            return true;
        }
        return false;
    }

    @TransactionalEventListener
    public synchronized void update(ScoreChanged event) {
        try {
            if (rebuildIfMissing()) {
                return;
            }
            // Повторная обработка события не должна увеличивать число аренд.
            long count = jdbc.queryForObject("select count(*) from rentals where server_id = ?",
                    Long.class, event.serverId());
            redis.opsForZSet().add(KEY, Long.toString(event.serverId()), count);
        } catch (DataAccessException ex) {
            needsRebuild = true;
            log.warn("Не удалось обновить рейтинг сервера {}", event.serverId(), ex);
        }
    }

    public List<Entry> top(int limit) {
        if (limit < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit должен быть положительным");
        }
        rebuildIfMissing();
        var scores = redis.opsForZSet().reverseRangeWithScores(KEY, 0, limit - 1L);
        var ids = scores.stream().map(item -> Long.valueOf(item.getValue())).toList();
        var names = servers.findAllById(ids).stream()
                .collect(Collectors.toMap(Server::getId, Server::getHostname));
        List<Entry> result = new ArrayList<>();
        for (var item : scores) {
            long id = Long.parseLong(item.getValue());
            result.add(new Entry(result.size() + 1L, id, names.get(id), item.getScore().longValue()));
        }
        return result;
    }

    public Entry place(long id) {
        var server = servers.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Сервер не найден"));
        String member = Long.toString(id);
        synchronized (this) {
            rebuildIfMissing();
            Long rank = redis.opsForZSet().reverseRank(KEY, member);
            if (rank == null) {
                rebuild();
                rank = redis.opsForZSet().reverseRank(KEY, member);
            }
            Double score = redis.opsForZSet().score(KEY, member);
            if (rank == null || score == null) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Рейтинг недоступен");
            }
            return new Entry(rank + 1, id, server.getHostname(), score.longValue());
        }
    }
}
