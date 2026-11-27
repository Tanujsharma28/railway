package com.resolverail.controller;

import com.resolverail.model.*;
import com.resolverail.repository.*;
import com.resolverail.service.ConflictDetectionService;
import com.resolverail.service.DigitalTwinSimulatorService;
import com.resolverail.service.RecoveryEngineService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class ControlCenterController {

    private final StationRepository stationRepository;
    private final TrackRepository trackRepository;
    private final TrainRepository trainRepository;
    private final IncidentRepository incidentRepository;
    private final RecoveryPlanRepository recoveryPlanRepository;
    private final RecoveryEngineService recoveryEngineService;
    private final DigitalTwinSimulatorService simulatorService;
    private final ConflictDetectionService conflictDetectionService;

    public ControlCenterController(StationRepository stationRepository,
                                   TrackRepository trackRepository,
                                   TrainRepository trainRepository,
                                   IncidentRepository incidentRepository,
                                   RecoveryPlanRepository recoveryPlanRepository,
                                   RecoveryEngineService recoveryEngineService,
                                   DigitalTwinSimulatorService simulatorService,
                                   ConflictDetectionService conflictDetectionService) {
        this.stationRepository = stationRepository;
        this.trackRepository = trackRepository;
        this.trainRepository = trainRepository;
        this.incidentRepository = incidentRepository;
        this.recoveryPlanRepository = recoveryPlanRepository;
        this.recoveryEngineService = recoveryEngineService;
        this.simulatorService = simulatorService;
        this.conflictDetectionService = conflictDetectionService;
    }

    @GetMapping("/network")
    public Map<String, Object> getNetwork() {
        return Map.of(
                "stations", stationRepository.findAll(),
                "tracks", trackRepository.findAll()
        );
    }

    @GetMapping("/trains")
    public List<Train> getTrains() {
        return trainRepository.findAll();
    }

    @GetMapping("/incidents")
    public List<Incident> getIncidents() {
        return incidentRepository.findAll();
    }

    @PostMapping("/incidents/inject")
    public ResponseEntity<Map<String, Object>> injectIncident(@RequestBody Map<String, Object> payload) {
        String source = (String) payload.getOrDefault("sourceStationCode", "HPU");
        String dest = (String) payload.getOrDefault("destinationStationCode", "MB");
        String typeStr = (String) payload.getOrDefault("type", "TRACK_BLOCKAGE");
        String severityStr = (String) payload.getOrDefault("severity", "CRITICAL");
        int clearance = ((Number) payload.getOrDefault("estimatedClearanceMinutes", 85)).intValue();
        String desc = (String) payload.getOrDefault("description",
                "Simulated " + typeStr.replace("_", " ") + " between " + source + " and " + dest);

        // Mark track as BLOCKED
        trackRepository.findAll().stream()
                .filter(t -> (t.getSourceCode().equals(source) && t.getDestinationCode().equals(dest)) ||
                             (t.getSourceCode().equals(dest) && t.getDestinationCode().equals(source)))
                .forEach(t -> {
                    t.setStatus(Track.TrackStatus.BLOCKED);
                    trackRepository.save(t);
                });

        Incident incident = new Incident(
                Incident.IncidentType.valueOf(typeStr),
                Incident.Severity.valueOf(severityStr),
                source, dest, desc, clearance
        );
        incident = incidentRepository.save(incident);

        List<RecoveryPlan> plans = recoveryEngineService.generatePlansForIncident(incident);

        return ResponseEntity.ok(Map.of(
                "incident", incident,
                "recoveryPlans", plans
        ));
    }

    @GetMapping("/recovery/{incidentId}/plans")
    public List<RecoveryPlan> getRecoveryPlans(@PathVariable Long incidentId) {
        return recoveryPlanRepository.findByIncidentIdOrderByOptimizationScoreDesc(incidentId);
    }

    @PostMapping("/recovery/plans/{planId}/approve")
    public ResponseEntity<RecoveryPlan> approvePlan(@PathVariable Long planId) {
        return ResponseEntity.ok(recoveryEngineService.approveAndExecutePlan(planId));
    }

    @PostMapping("/simulation/toggle")
    public Map<String, Object> toggleSimulation(@RequestBody(required = false) Map<String, Object> body) {
        if (body != null && body.containsKey("running")) {
            simulatorService.setRunning((Boolean) body.get("running"));
        } else {
            simulatorService.setRunning(!simulatorService.isRunning());
        }
        if (body != null && body.containsKey("speed")) {
            simulatorService.setSpeedMultiplier(((Number) body.get("speed")).intValue());
        }
        return Map.of(
                "running", simulatorService.isRunning(),
                "speed", simulatorService.getSpeedMultiplier()
        );
    }

    @PostMapping("/simulation/reset")
    public Map<String, Object> resetSimulation() {
        trackRepository.findAll().forEach(t -> {
            t.setStatus(Track.TrackStatus.OPERATIONAL);
            trackRepository.save(t);
        });
        incidentRepository.deleteAll();
        recoveryPlanRepository.deleteAll();
        trainRepository.findAll().forEach(tr -> {
            tr.setStatus("ON_TIME");
            tr.setDelayMinutes(0);
            tr.setCurrentRouteIndex(0);
            tr.setSegmentProgress(0.0);
            trainRepository.save(tr);
        });
        return Map.of("status", "RESET_COMPLETE");
    }

    @GetMapping("/conflicts")
    public List<ConflictDetectionService.ConflictAlert> getConflicts() {
        return conflictDetectionService.detectLiveConflicts();
    }

    @GetMapping("/analytics")
    public Map<String, Object> getAnalytics() {
        return conflictDetectionService.getAnalyticsSummary();
    }

    @PostMapping("/trains/{trainNumber}/reassign-platform")
    public ResponseEntity<Train> reassignPlatform(@PathVariable String trainNumber) {
        return trainRepository.findByTrainNumber(trainNumber).map(train -> {
            int nextPf = (train.getAssignedPlatform() % 6) + 1;
            train.setAssignedPlatform(nextPf);
            return ResponseEntity.ok(trainRepository.save(train));
        }).orElse(ResponseEntity.notFound().build());
    }
}
