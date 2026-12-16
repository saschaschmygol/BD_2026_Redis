package ru.example.hosting.web;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.example.hosting.dto.Requests;
import ru.example.hosting.dto.Views;
import ru.example.hosting.service.ServerService;
import ru.example.hosting.service.ServerViewCounter;
import java.util.List;
@RestController @RequestMapping("/api/servers")
public class ServerController {
    private final ServerService service;
    private final ServerViewCounter counter;

    public ServerController(ServerService service, ServerViewCounter counter) {
        this.service = service;
        this.counter = counter;
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public Views.ServerView create(@Valid @RequestBody Requests.ServerCreate request) { return service.create(request); }
    @GetMapping public List<Views.ServerView> list(@RequestParam(required=false) String status, @RequestParam(required=false) Long dataCenterId, @RequestParam(required=false) Integer minRamGb) { return service.list(status, dataCenterId, minRamGb); }
    @GetMapping("/by-status/{status}") public List<Views.ServerView> byStatus(@PathVariable ru.example.hosting.model.ServerStatus status) { return service.byStatus(status); }
    @GetMapping("/{id}")
    public Views.ServerView get(@PathVariable long id, HttpServletResponse response) {
        Views.ServerView server = service.get(id);
        counter.recordView(id).ifPresent(count -> response.setHeader("X-View-Count", count.toString()));
        return server;
    }
    @GetMapping("/rental-counts") public List<Views.ServerRentalCount> rentalCounts() { return service.rentalCounts(); }
}
