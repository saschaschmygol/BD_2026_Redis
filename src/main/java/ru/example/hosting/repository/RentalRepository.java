package ru.example.hosting.repository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.example.hosting.model.Rental;
import java.util.List;
public interface RentalRepository extends JpaRepository<Rental, Long> {
    @EntityGraph(attributePaths = {"client", "server"})
    @Query("select r from Rental r where r.client.id = :clientId order by r.startDate desc")
    List<Rental> findDetailedByClientId(@Param("clientId") Long clientId);
}
