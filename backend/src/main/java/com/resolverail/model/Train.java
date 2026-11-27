package com.resolverail.model;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "trains")
public class Train {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String trainNumber;

    @Column(nullable = false)
    private String trainName;

    @Enumerated(EnumType.STRING)
    private TrainCategory category;

    private int priority; // 1 = Highest (Rajdhani/Vande Bharat), 5 = Freight

    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn(name = "route_order")
    private List<String> routeStations;

    private int currentRouteIndex = 0;
    private double segmentProgress = 0.0; // 0.0 to 1.0 between current and next station
    private int delayMinutes = 0;
    private int assignedPlatform = 1;
    private String status = "ON_TIME"; // ON_TIME, DELAYED, REROUTED, HELD, ARRIVED

    public enum TrainCategory {
        VANDE_BHARAT, RAJDHANI, SHATABDI, SUPERFAST, EXPRESS, FREIGHT
    }

    public Train() {}

    public Train(String trainNumber, String trainName, TrainCategory category, int priority, List<String> routeStations, int assignedPlatform) {
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.category = category;
        this.priority = priority;
        this.routeStations = routeStations;
        this.assignedPlatform = assignedPlatform;
    }

    public String getCurrentStationCode() {
        if (routeStations == null || routeStations.isEmpty()) return "";
        return routeStations.get(Math.min(currentRouteIndex, routeStations.size() - 1));
    }

    public String getNextStationCode() {
        if (routeStations == null || currentRouteIndex + 1 >= routeStations.size()) return getCurrentStationCode();
        return routeStations.get(currentRouteIndex + 1);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTrainNumber() { return trainNumber; }
    public void setTrainNumber(String trainNumber) { this.trainNumber = trainNumber; }
    public String getTrainName() { return trainName; }
    public void setTrainName(String trainName) { this.trainName = trainName; }
    public TrainCategory getCategory() { return category; }
    public void setCategory(TrainCategory category) { this.category = category; }
    public int getPriority() { return priority; }
    public void setPriority(int priority) { this.priority = priority; }
    public List<String> getRouteStations() { return routeStations; }
    public void setRouteStations(List<String> routeStations) { this.routeStations = routeStations; }
    public int getCurrentRouteIndex() { return currentRouteIndex; }
    public void setCurrentRouteIndex(int currentRouteIndex) { this.currentRouteIndex = currentRouteIndex; }
    public double getSegmentProgress() { return segmentProgress; }
    public void setSegmentProgress(double segmentProgress) { this.segmentProgress = segmentProgress; }
    public int getDelayMinutes() { return delayMinutes; }
    public void setDelayMinutes(int delayMinutes) { this.delayMinutes = delayMinutes; }
    public int getAssignedPlatform() { return assignedPlatform; }
    public void setAssignedPlatform(int assignedPlatform) { this.assignedPlatform = assignedPlatform; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
