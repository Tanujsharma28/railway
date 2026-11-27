package com.resolverail.model;

import jakarta.persistence.*;

@Entity
@Table(name = "tracks")
public class Track {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String sourceCode;

    @Column(nullable = false)
    private String destinationCode;

    private double distanceKm;
    private int travelTimeMinutes;
    private int capacity;

    @Enumerated(EnumType.STRING)
    private TrackStatus status = TrackStatus.OPERATIONAL;

    public enum TrackStatus {
        OPERATIONAL, BLOCKED, CONGESTED, MAINTENANCE
    }

    public Track() {}

    public Track(String sourceCode, String destinationCode, double distanceKm, int travelTimeMinutes, int capacity) {
        this.sourceCode = sourceCode;
        this.destinationCode = destinationCode;
        this.distanceKm = distanceKm;
        this.travelTimeMinutes = travelTimeMinutes;
        this.capacity = capacity;
        this.status = TrackStatus.OPERATIONAL;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSourceCode() { return sourceCode; }
    public void setSourceCode(String sourceCode) { this.sourceCode = sourceCode; }
    public String getDestinationCode() { return destinationCode; }
    public void setDestinationCode(String destinationCode) { this.destinationCode = destinationCode; }
    public double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(double distanceKm) { this.distanceKm = distanceKm; }
    public int getTravelTimeMinutes() { return travelTimeMinutes; }
    public void setTravelTimeMinutes(int travelTimeMinutes) { this.travelTimeMinutes = travelTimeMinutes; }
    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    public TrackStatus getStatus() { return status; }
    public void setStatus(TrackStatus status) { this.status = status; }
}
