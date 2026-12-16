package ru.example.hosting.service;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.example.hosting.dto.Requests;
import ru.example.hosting.dto.Views;
import ru.example.hosting.model.DataCenter;
import ru.example.hosting.repository.DataCenterRepository;
import java.util.List;
@Service
public class DataCenterService {
    private final DataCenterRepository repository;
    public DataCenterService(DataCenterRepository repository) { this.repository=repository; }
    @Transactional public Views.DataCenterView create(Requests.DataCenterCreate request) { return Views.DataCenterView.of(repository.save(new DataCenter(request.name(), request.location()))); }
    @Transactional(readOnly = true) public List<Views.DataCenterView> list() { return repository.findAll().stream().map(Views.DataCenterView::of).toList(); }
}
