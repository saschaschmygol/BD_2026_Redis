package ru.example.hosting.web;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.example.hosting.dto.Requests;
import ru.example.hosting.dto.Views;
import ru.example.hosting.service.RentalService;
import java.util.List;
@RestController @RequestMapping("/api/rentals")
public class RentalController {
    private final RentalService service;
    public RentalController(RentalService service) { this.service=service; }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public Views.RentalView create(@Valid @RequestBody Requests.RentalCreate request) { return service.create(request); }
    @GetMapping("/by-client/{clientId}") public List<Views.RentalView> byClient(@PathVariable long clientId) { return service.byClient(clientId); }
}
