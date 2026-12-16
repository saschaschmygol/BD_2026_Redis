package ru.example.hosting.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.example.hosting.model.WarrantyCard;
public interface WarrantyCardRepository extends JpaRepository<WarrantyCard, Long> {}
