package ru.example.hosting.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.example.hosting.model.DataCenter;
public interface DataCenterRepository extends JpaRepository<DataCenter, Long> {}
