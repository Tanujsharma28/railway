package com.resolverail.model;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "recovery_plans")
public class RecoveryPlan {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long incidentId;
    private String planCode; // PLAN_A, PLAN_B, PLAN_C
    private String title;
    private String strategyType; // WAIT_FOR_CLEARANCE, ALTERNATIVE_ROUTE, PRIORITY_RESCHEDULE
    private int estimatedDelayMinutes;
    private int affectedTrainsCount;
    private double extraDistanceKm;
    private double optimizationScore; // Higher is better (0 - 100)
    private boolean recommended;

    @Enumerated(EnumType.STRING)
    private PlanStatus status = PlanStatus.PROPOSED;

    @Column(length = 1000)
    private String explanation;

    @ElementCollection(fetch = FetchType.EAGER)
    private List<String> newRouteStations;

    private String targetTrainNumber;

    public enum PlanStatus {
        PROPOSED, APPROVED, REJECTED, EXECUTED
    }

    public RecoveryPlan() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getIncidentId() { return incidentId; }
    public void setIncidentId(Long incidentId) { this.incidentId = incidentId; }
    public String getPlanCode() { return planCode; }
    public void setPlanCode(String planCode) { this.planCode = planCode; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getStrategyType() { return strategyType; }
    public void setStrategyType(String strategyType) { this.strategyType = strategyType; }
    public int getEstimatedDelayMinutes() { return estimatedDelayMinutes; }
    public void setEstimatedDelayMinutes(int estimatedDelayMinutes) { this.estimatedDelayMinutes = estimatedDelayMinutes; }
    public int getAffectedTrainsCount() { return affectedTrainsCount; }
    public void setAffectedTrainsCount(int affectedTrainsCount) { this.affectedTrainsCount = affectedTrainsCount; }
    public double getExtraDistanceKm() { return extraDistanceKm; }
    public void setExtraDistanceKm(double extraDistanceKm) { this.extraDistanceKm = extraDistanceKm; }
    public double getOptimizationScore() { return optimizationScore; }
    public void setOptimizationScore(double optimizationScore) { this.optimizationScore = optimizationScore; }
    public boolean isRecommended() { return recommended; }
    public void setRecommended(boolean recommended) { this.recommended = recommended; }
    public PlanStatus getStatus() { return status; }
    public void setStatus(PlanStatus status) { this.status = status; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public List<String> getNewRouteStations() { return newRouteStations; }
    public void setNewRouteStations(List<String> newRouteStations) { this.newRouteStations = newRouteStations; }
    public String getTargetTrainNumber() { return targetTrainNumber; }
    public void setTargetTrainNumber(String targetTrainNumber) { this.targetTrainNumber = targetTrainNumber; }
}
