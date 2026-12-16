package ru.example.hosting.repository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.example.hosting.model.Server;
import ru.example.hosting.model.ServerStatus;
import java.util.List;
import java.util.Optional;
public interface ServerRepository extends JpaRepository<Server, Long> {
    List<Server> findByStatus(ServerStatus status);
    @EntityGraph(attributePaths = {"dataCenter", "warrantyCard"})
    @Query("select s from Server s where s.id = :id")
    Optional<Server> findDetailedById(@Param("id") Long id);
    @Query(value = "SELECT s.id AS serverId, s.hostname, COUNT(r.id) AS rentalCount FROM servers s LEFT JOIN rentals r ON r.server_id = s.id GROUP BY s.id, s.hostname ORDER BY rentalCount DESC", nativeQuery = true)
    List<Object[]> countRentalsByServer();
}
