package ru.example.hosting.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name = "servers")
public class Server {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "server_seq")
    @SequenceGenerator(name = "server_seq", sequenceName = "servers_seq", allocationSize = 50)
    private Long id;
    @Column(nullable = false, unique = true, length = 120) private String hostname;
    @Column(name = "cpu_cores", nullable = false) private int cpuCores;
    @Column(name = "ram_gb", nullable = false) private int ramGb;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private ServerStatus status;
    @Version @Column(nullable = false) private long version;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "data_center_id", nullable = false) private DataCenter dataCenter;
    @OneToOne(mappedBy = "server", fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE}, orphanRemoval = true)
    private WarrantyCard warrantyCard;
    @OneToMany(mappedBy = "server", fetch = FetchType.LAZY)
    private List<Rental> rentals = new ArrayList<>();

    protected Server() {}
    public Server(String hostname, int cpuCores, int ramGb, ServerStatus status) { this.hostname=hostname; this.cpuCores=cpuCores; this.ramGb=ramGb; this.status=status; }
    public void setDataCenter(DataCenter dataCenter) { this.dataCenter=dataCenter; }
    public void setWarrantyCard(WarrantyCard card) { if (this.warrantyCard != null) this.warrantyCard.setServer(null); this.warrantyCard=card; if (card != null && card.getServer() != this) card.setServer(this); }
    public void addRental(Rental rental) { rentals.add(rental); rental.setServer(this); }
    public void removeRental(Rental rental) { rentals.remove(rental); rental.setServer(null); }
    public Long getId() { return id; }
    public String getHostname() { return hostname; }
    public int getCpuCores() { return cpuCores; }
    public int getRamGb() { return ramGb; }
    public ServerStatus getStatus() { return status; }
    public long getVersion() { return version; }
    public DataCenter getDataCenter() { return dataCenter; }
    public WarrantyCard getWarrantyCard() { return warrantyCard; }
    public List<Rental> getRentals() { return rentals; }
    @Override public boolean equals(Object o) { return this == o || o instanceof Server that && id != null && id.equals(that.id); }
    @Override public int hashCode() { return getClass().hashCode(); }
}
