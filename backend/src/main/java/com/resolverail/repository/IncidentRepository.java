package com.resolverail.repository;

import com.resolverail.model.Incident;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface IncidentRepository extends JpaRepository<Incident, Long> {
    List<Incident> findByStatusNot(Incident.IncidentStatus status);
}
