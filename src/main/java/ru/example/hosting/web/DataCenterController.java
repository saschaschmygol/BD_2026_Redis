package ru.example.hosting.web;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.example.hosting.dto.Requests;
import ru.example.hosting.dto.Views;
import ru.example.hosting.service.DataCenterService;
import java.util.List;
@RestController @RequestMapping("/api/data-centers")
public class DataCenterController {
    private final DataCenterService service;
    public DataCenterController(DataCenterService service) { this.service=service; }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public Views.DataCenterView create(@Valid @RequestBody Requests.DataCenterCreate request) { return service.create(request); }
    @GetMapping public List<Views.DataCenterView> list() { return service.list(); }
}
