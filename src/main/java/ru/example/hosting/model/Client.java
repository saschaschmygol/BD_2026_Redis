package ru.example.hosting.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name = "clients")
public class Client {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "client_seq")
    @SequenceGenerator(name = "client_seq", sequenceName = "clients_seq", allocationSize = 50)
    private Long id;
    @Column(nullable = false, length = 160) private String name;
    @Column(nullable = false, unique = true, length = 200) private String email;
    @OneToMany(mappedBy = "client", fetch = FetchType.LAZY)
    private List<Rental> rentals = new ArrayList<>();
    protected Client() {}
    public Client(String name, String email) { this.name=name; this.email=email; }
    public void addRental(Rental rental) { rentals.add(rental); rental.setClient(this); }
    public void removeRental(Rental rental) { rentals.remove(rental); rental.setClient(null); }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public List<Rental> getRentals() { return rentals; }
    @Override public boolean equals(Object o) { return this == o || o instanceof Client that && id != null && id.equals(that.id); }
    @Override public int hashCode() { return getClass().hashCode(); }
}
