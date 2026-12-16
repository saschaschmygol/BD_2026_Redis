package ru.example.hosting.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.example.hosting.service.ServerRanking;

import java.util.List;

@RestController
@RequestMapping("/api/servers/ranking")
public class ServerRankingController {
    private final ServerRanking ranking;

    public ServerRankingController(ServerRanking ranking) {
        this.ranking = ranking;
    }

    @GetMapping
    public List<ServerRanking.Entry> top(@RequestParam(defaultValue = "10") int limit) {
        return ranking.top(limit);
    }

    @GetMapping("/{id}")
    public ServerRanking.Entry place(@PathVariable long id) {
        return ranking.place(id);
    }
}
