package ru.example.hosting.service;

import org.springframework.http.HttpStatus;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.example.hosting.dto.Requests;
import ru.example.hosting.dto.Views;
import ru.example.hosting.model.*;
import ru.example.hosting.repository.ClientRepository;
import ru.example.hosting.repository.RentalRepository;
import ru.example.hosting.repository.ServerRepository;
import java.util.List;

@Service
public class RentalService {
    private final RentalRepository rentals;
    private final ClientRepository clients;
    private final ServerRepository servers;
    private final ApplicationEventPublisher events;
    public RentalService(RentalRepository rentals, ClientRepository clients, ServerRepository servers,
                         ApplicationEventPublisher events) {
        this.rentals = rentals;
        this.clients = clients;
        this.servers = servers;
        this.events = events;
    }
    @Transactional public Views.RentalView create(Requests.RentalCreate request) {
        Client client=clients.findById(request.clientId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Клиент не найден"));
        Server server=servers.findById(request.serverId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Сервер не найден"));
        Rental rental=new Rental(request.startDate(), request.endDate(), request.monthlyPrice());
        client.addRental(rental); server.addRental(rental);
        Views.RentalView view = Views.RentalView.of(rentals.save(rental));
        events.publishEvent(new ServerRanking.ScoreChanged(server.getId()));
        return view;
    }
    @Transactional(readOnly = true) public List<Views.RentalView> byClient(long clientId) {
        return rentals.findDetailedByClientId(clientId).stream().map(Views.RentalView::of).toList();
    }
}
