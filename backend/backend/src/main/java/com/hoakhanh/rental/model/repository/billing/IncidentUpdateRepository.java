package com.hoakhanh.rental.model.repository.billing;

import com.hoakhanh.rental.model.entity.billing.IncidentUpdate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentUpdateRepository extends JpaRepository<IncidentUpdate, Long> {
    List<IncidentUpdate> findByIncident_IdOrderByCreatedAtAsc(Long incidentId);
}
