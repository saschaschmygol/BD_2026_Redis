package ru.example.hosting.service;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.example.hosting.dto.Requests;
import ru.example.hosting.dto.Views;
import ru.example.hosting.model.Client;
import ru.example.hosting.repository.ClientRepository;
import java.util.List;
@Service
public class ClientService {
    private final ClientRepository repository;
    public ClientService(ClientRepository repository) { this.repository=repository; }
    @Transactional public Views.ClientView create(Requests.ClientCreate request) { return Views.ClientView.of(repository.save(new Client(request.name(), request.email()))); }
    @Transactional(readOnly = true) public List<Views.ClientView> list() { return repository.findAll().stream().map(Views.ClientView::of).toList(); }
}
