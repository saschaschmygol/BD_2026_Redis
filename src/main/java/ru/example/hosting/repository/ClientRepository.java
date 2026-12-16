package ru.example.hosting.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.example.hosting.model.Client;
public interface ClientRepository extends JpaRepository<Client, Long> {}
