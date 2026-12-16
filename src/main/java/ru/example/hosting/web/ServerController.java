package ru.example.hosting.web;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.example.hosting.dto.Requests;
import ru.example.hosting.dto.Views;
import ru.example.hosting.service.ServerService;
import java.util.List;
@RestController @RequestMapping("/api/servers")
public class ServerController {
    private final ServerService service;
    public ServerController(ServerService service) { this.service=service; }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public Views.ServerView create(@Valid @RequestBody Requests.ServerCreate request) { return service.create(request); }
    @GetMapping public List<Views.ServerView> list(@RequestParam(required=false) String status, @RequestParam(required=false) Long dataCenterId, @RequestParam(required=false) Integer minRamGb) { return service.list(status, dataCenterId, minRamGb); }
    @GetMapping("/by-status/{status}") public List<Views.ServerView> byStatus(@PathVariable ru.example.hosting.model.ServerStatus status) { return service.byStatus(status); }
    @GetMapping("/{id}") public Views.ServerView get(@PathVariable long id) { return service.get(id); }
    @GetMapping("/rental-counts") public List<Views.ServerRentalCount> rentalCounts() { return service.rentalCounts(); }
}
