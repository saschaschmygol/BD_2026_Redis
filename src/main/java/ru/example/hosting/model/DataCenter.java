package ru.example.hosting.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name = "data_centers")
public class DataCenter {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "data_center_seq")
    @SequenceGenerator(name = "data_center_seq", sequenceName = "data_centers_seq", allocationSize = 50)
    private Long id;
    @Column(nullable = false, unique = true, length = 120) private String name;
    @Column(nullable = false, length = 200) private String location;
    @OneToMany(mappedBy = "dataCenter", fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE}, orphanRemoval = true)
    private List<Server> servers = new ArrayList<>();

    protected DataCenter() {}
    public DataCenter(String name, String location) { this.name = name; this.location = location; }
    public void addServer(Server server) { servers.add(server); server.setDataCenter(this); }
    public void removeServer(Server server) { servers.remove(server); server.setDataCenter(null); }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getLocation() { return location; }
    public List<Server> getServers() { return servers; }
    @Override public boolean equals(Object o) { return this == o || o instanceof DataCenter that && id != null && id.equals(that.id); }
    @Override public int hashCode() { return getClass().hashCode(); }
}
