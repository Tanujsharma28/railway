package com.resolverail.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "incidents")
public class Incident {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private IncidentType type;

    @Enumerated(EnumType.STRING)
    private Severity severity;

    @Enumerated(EnumType.STRING)
    private IncidentStatus status = IncidentStatus.OPEN;

    private String sourceStationCode;
    private String destinationStationCode;
    private String description;
    private int estimatedClearanceMinutes;
    private LocalDateTime createdAt = LocalDateTime.now();

    public enum IncidentType {
        TRACK_BLOCKAGE, SIGNAL_FAILURE, TRAIN_BREAKDOWN, WEATHER_DISRUPTION, PLATFORM_UNAVAILABLE
    }

    public enum Severity {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    public enum IncidentStatus {
        OPEN, INVESTIGATING, RESOLVED
    }

    public Incident() {}

    public Incident(IncidentType type, Severity severity, String sourceStationCode, String destinationStationCode, String description, int estimatedClearanceMinutes) {
        this.type = type;
        this.severity = severity;
        this.sourceStationCode = sourceStationCode;
        this.destinationStationCode = destinationStationCode;
        this.description = description;
        this.estimatedClearanceMinutes = estimatedClearanceMinutes;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public IncidentType getType() { return type; }
    public void setType(IncidentType type) { this.type = type; }
    public Severity getSeverity() { return severity; }
    public void setSeverity(Severity severity) { this.severity = severity; }
    public IncidentStatus getStatus() { return status; }
    public void setStatus(IncidentStatus status) { this.status = status; }
    public String getSourceStationCode() { return sourceStationCode; }
    public void setSourceStationCode(String sourceStationCode) { this.sourceStationCode = sourceStationCode; }
    public String getDestinationStationCode() { return destinationStationCode; }
    public void setDestinationStationCode(String destinationStationCode) { this.destinationStationCode = destinationStationCode; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getEstimatedClearanceMinutes() { return estimatedClearanceMinutes; }
    public void setEstimatedClearanceMinutes(int estimatedClearanceMinutes) { this.estimatedClearanceMinutes = estimatedClearanceMinutes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
