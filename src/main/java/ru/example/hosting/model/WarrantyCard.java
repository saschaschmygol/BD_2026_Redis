package ru.example.hosting.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity @Table(name = "warranty_cards")
public class WarrantyCard {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "warranty_seq")
    @SequenceGenerator(name = "warranty_seq", sequenceName = "warranty_cards_seq", allocationSize = 50)
    private Long id;
    @Column(name = "serial_number", nullable = false, unique = true, length = 100) private String serialNumber;
    @Column(name = "valid_until", nullable = false) private LocalDate validUntil;
    @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "server_id", nullable = false, unique = true)
    private Server server;
    protected WarrantyCard() {}
    public WarrantyCard(String serialNumber, LocalDate validUntil) { this.serialNumber=serialNumber; this.validUntil=validUntil; }
    public void setServer(Server server) { this.server=server; }
    public Long getId() { return id; }
    public String getSerialNumber() { return serialNumber; }
    public LocalDate getValidUntil() { return validUntil; }
    public Server getServer() { return server; }
    @Override public boolean equals(Object o) { return this == o || o instanceof WarrantyCard that && id != null && id.equals(that.id); }
    @Override public int hashCode() { return getClass().hashCode(); }
}
