package ru.example.hosting.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity @Table(name = "rentals", uniqueConstraints = @UniqueConstraint(columnNames = {"server_id", "client_id", "start_date"}))
public class Rental {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "rental_seq")
    @SequenceGenerator(name = "rental_seq", sequenceName = "rentals_seq", allocationSize = 50)
    private Long id;
    @Column(name = "start_date", nullable = false) private LocalDate startDate;
    @Column(name = "end_date") private LocalDate endDate;
    @Column(name = "monthly_price", nullable = false, precision = 12, scale = 2) private BigDecimal monthlyPrice;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "client_id", nullable = false)
    private Client client;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "server_id", nullable = false)
    private Server server;
    protected Rental() {}
    public Rental(LocalDate startDate, LocalDate endDate, BigDecimal monthlyPrice) { this.startDate=startDate; this.endDate=endDate; this.monthlyPrice=monthlyPrice; }
    public void setClient(Client client) { this.client=client; }
    public void setServer(Server server) { this.server=server; }
    public Long getId() { return id; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public BigDecimal getMonthlyPrice() { return monthlyPrice; }
    public Client getClient() { return client; }
    public Server getServer() { return server; }
    @Override public boolean equals(Object o) { return this == o || o instanceof Rental that && id != null && id.equals(that.id); }
    @Override public int hashCode() { return getClass().hashCode(); }
}
