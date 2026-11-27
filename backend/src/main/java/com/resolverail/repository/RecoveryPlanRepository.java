package com.resolverail.repository;

import com.resolverail.model.RecoveryPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RecoveryPlanRepository extends JpaRepository<RecoveryPlan, Long> {
    List<RecoveryPlan> findByIncidentIdOrderByOptimizationScoreDesc(Long incidentId);
}
