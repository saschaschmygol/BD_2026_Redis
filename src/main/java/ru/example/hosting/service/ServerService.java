package ru.example.hosting.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.example.hosting.dto.Requests;
import ru.example.hosting.dto.Views;
import ru.example.hosting.model.*;
import ru.example.hosting.repository.DataCenterRepository;
import ru.example.hosting.repository.ServerRepository;
import ru.example.hosting.dto.Views.ServerRentalCount;
import java.util.ArrayList;
import java.util.List;

@Service
public class ServerService {
    private final ServerRepository servers;
    private final DataCenterRepository dataCenters;
    @PersistenceContext private EntityManager entityManager;
    private final ApplicationEventPublisher events;
    public ServerService(ServerRepository servers, DataCenterRepository dataCenters, ApplicationEventPublisher events) {
        this.servers = servers;
        this.dataCenters = dataCenters;
        this.events = events;
    }

    @Transactional public Views.ServerView create(Requests.ServerCreate request) {
        DataCenter center = dataCenters.findById(request.dataCenterId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Дата-центр не найден"));
        Server server = new Server(request.hostname(), request.cpuCores(), request.ramGb(), request.status());
        center.addServer(server);
        server.setWarrantyCard(new WarrantyCard(request.warrantySerial(), request.warrantyValidUntil()));
        Views.ServerView view = Views.ServerView.of(servers.save(server));
        events.publishEvent(new ServerRanking.ScoreChanged(view.id()));
        return view;
    }
    @Transactional(readOnly = true) public List<Views.ServerView> list(String status, Long dataCenterId, Integer minRamGb) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Server> query = cb.createQuery(Server.class);
        Root<Server> root = query.from(Server.class);
        List<Predicate> filters = new ArrayList<>();
        if (status != null && !status.isBlank()) {
            try { filters.add(cb.equal(root.get("status"), ServerStatus.valueOf(status.toUpperCase()))); }
            catch (IllegalArgumentException ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Неизвестный status"); }
        }
        if (dataCenterId != null) filters.add(cb.equal(root.get("dataCenter").get("id"), dataCenterId));
        if (minRamGb != null) filters.add(cb.greaterThanOrEqualTo(root.get("ramGb"), minRamGb));
        root.fetch("dataCenter", JoinType.LEFT);
        root.fetch("warrantyCard", JoinType.LEFT);
        query.select(root).distinct(true).where(filters.toArray(Predicate[]::new)).orderBy(cb.asc(root.get("hostname")));
        return entityManager.createQuery(query).getResultList().stream().map(ServerService::toView).toList();
    }
    @Transactional(readOnly = true) public Views.ServerView get(long id) {
        return servers.findDetailedById(id).map(Views.ServerView::of).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Сервер не найден"));
    }
    @Transactional(readOnly = true) public List<Views.ServerView> byStatus(ServerStatus status) {
        return servers.findByStatus(status).stream().map(ServerService::toView).toList();
    }
    @Transactional(readOnly = true) public List<ServerRentalCount> rentalCounts() {
        return servers.countRentalsByServer().stream().map(row -> new ServerRentalCount(((Number) row[0]).longValue(), (String) row[1], ((Number) row[2]).longValue())).toList();
    }
    private static Views.ServerView toView(Server server) {
        return new Views.ServerView(server.getId(), server.getHostname(), server.getCpuCores(), server.getRamGb(), server.getStatus(), server.getVersion(), Views.DataCenterView.of(server.getDataCenter()), server.getWarrantyCard() == null ? null : Views.WarrantyView.of(server.getWarrantyCard()));
    }
}
