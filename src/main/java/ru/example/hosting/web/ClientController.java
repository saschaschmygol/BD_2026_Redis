package ru.example.hosting.web;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.example.hosting.dto.Requests;
import ru.example.hosting.dto.Views;
import ru.example.hosting.service.ClientService;
import java.util.List;
@RestController @RequestMapping("/api/clients")
public class ClientController {
    private final ClientService service;
    public ClientController(ClientService service) { this.service=service; }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public Views.ClientView create(@Valid @RequestBody Requests.ClientCreate request) { return service.create(request); }
    @GetMapping public List<Views.ClientView> list() { return service.list(); }
}
