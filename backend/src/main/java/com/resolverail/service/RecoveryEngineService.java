package com.resolverail.service;

import com.resolverail.model.*;
import com.resolverail.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class RecoveryEngineService {

    private final TrainRepository trainRepository;
    private final TrackRepository trackRepository;
    private final IncidentRepository incidentRepository;
    private final RecoveryPlanRepository recoveryPlanRepository;
    private final RouteFinderService routeFinderService;

    public RecoveryEngineService(TrainRepository trainRepository,
                                 TrackRepository trackRepository,
                                 IncidentRepository incidentRepository,
                                 RecoveryPlanRepository recoveryPlanRepository,
                                 RouteFinderService routeFinderService) {
        this.trainRepository = trainRepository;
        this.trackRepository = trackRepository;
        this.incidentRepository = incidentRepository;
        this.recoveryPlanRepository = recoveryPlanRepository;
        this.routeFinderService = routeFinderService;
    }

    @Transactional
    public List<RecoveryPlan> generatePlansForIncident(Incident incident) {
        List<Train> allTrains = trainRepository.findAll();
        List<Train> affectedTrains = findAffectedTrains(allTrains, incident.getSourceStationCode(), incident.getDestinationStationCode());

        int affectedCount = Math.max(1, affectedTrains.size());
        Train primaryTrain = affectedTrains.isEmpty() ? allTrains.get(0) : affectedTrains.get(0);

        List<RecoveryPlan> plans = new ArrayList<>();

        // Plan A: Wait for Clearance (Baseline)
        int waitDelay = incident.getEstimatedClearanceMinutes() > 0 ? incident.getEstimatedClearanceMinutes() : 85;
        RecoveryPlan planA = new RecoveryPlan();
        planA.setIncidentId(incident.getId());
        planA.setPlanCode("PLAN_A");
        planA.setTitle("Hold & Wait for Track Clearance");
        planA.setStrategyType("WAIT_FOR_CLEARANCE");
        planA.setEstimatedDelayMinutes(waitDelay);
        planA.setAffectedTrainsCount(affectedCount);
        planA.setExtraDistanceKm(0.0);
        planA.setOptimizationScore(42.0);
        planA.setRecommended(false);
        planA.setTargetTrainNumber(primaryTrain.getTrainNumber());
        planA.setNewRouteStations(new ArrayList<>(primaryTrain.getRouteStations()));
        planA.setExplanation("Retains original route and platform slots, but incurs full " + waitDelay + " min clearance delay and risks cascading platform conflicts.");
        plans.add(planA);

        // Plan B: Alternative Route via Dijkstra
        String origin = primaryTrain.getCurrentStationCode();
        String finalDest = primaryTrain.getRouteStations().get(primaryTrain.getRouteStations().size() - 1);
        RouteFinderService.RouteResult altRoute = routeFinderService.findShortestOperationalRoute(origin, finalDest);

        int altDelay = altRoute.found() ? Math.max(20, (int) (waitDelay * 0.4)) : waitDelay + 15;
        double extraKm = altRoute.found() ? 38.5 : 0.0;
        double planBScore = altRoute.found() ? 94.5 : 30.0;

        RecoveryPlan planB = new RecoveryPlan();
        planB.setIncidentId(incident.getId());
        planB.setPlanCode("PLAN_B");
        planB.setTitle("Dynamic Reroute via Alternate Corridor");
        planB.setStrategyType("ALTERNATIVE_ROUTE");
        planB.setEstimatedDelayMinutes(altDelay);
        planB.setAffectedTrainsCount(1);
        planB.setExtraDistanceKm(extraKm);
        planB.setOptimizationScore(planBScore);
        planB.setRecommended(altRoute.found());
        planB.setTargetTrainNumber(primaryTrain.getTrainNumber());
        planB.setNewRouteStations(altRoute.found() ? altRoute.path() : new ArrayList<>(primaryTrain.getRouteStations()));
        planB.setExplanation(altRoute.found()
                ? "Dijkstra pathfinder identified operational bypass (" + String.join(" -> ", altRoute.path()) + "). Cuts delay by " + (waitDelay - altDelay) + " min and prevents downstream cascading."
                : "No alternate operational corridor available; fallback required.");
        plans.add(planB);

        // Plan C: Priority Rescheduling & Platform Reassignment
        int reschedDelay = Math.max(35, (int) (waitDelay * 0.65));
        RecoveryPlan planC = new RecoveryPlan();
        planC.setIncidentId(incident.getId());
        planC.setPlanCode("PLAN_C");
        planC.setTitle("Priority Reschedule & Platform Swap");
        planC.setStrategyType("PRIORITY_RESCHEDULE");
        planC.setEstimatedDelayMinutes(reschedDelay);
        planC.setAffectedTrainsCount(Math.min(allTrains.size(), affectedCount + 1));
        planC.setExtraDistanceKm(0.0);
        planC.setOptimizationScore(71.0);
        planC.setRecommended(!altRoute.found());
        planC.setTargetTrainNumber(primaryTrain.getTrainNumber());
        planC.setNewRouteStations(new ArrayList<>(primaryTrain.getRouteStations()));
        planC.setExplanation("Holds low-priority freight/express trains to clear Platform 2 & 3 for " + primaryTrain.getTrainName() + ", reducing peak delay to " + reschedDelay + " min.");
        plans.add(planC);

        return recoveryPlanRepository.saveAll(plans);
    }

    @Transactional
    public RecoveryPlan approveAndExecutePlan(Long planId) {
        RecoveryPlan plan = recoveryPlanRepository.findById(planId)
                .orElseThrow(() -> new RuntimeException("Recovery plan not found: " + planId));

        plan.setStatus(RecoveryPlan.PlanStatus.EXECUTED);
        recoveryPlanRepository.save(plan);

        // Apply to target train
        if (plan.getTargetTrainNumber() != null) {
            trainRepository.findByTrainNumber(plan.getTargetTrainNumber()).ifPresent(train -> {
                if ("ALTERNATIVE_ROUTE".equals(plan.getStrategyType()) && plan.getNewRouteStations() != null && !plan.getNewRouteStations().isEmpty()) {
                    train.setRouteStations(new ArrayList<>(plan.getNewRouteStations()));
                    train.setCurrentRouteIndex(0);
                    train.setSegmentProgress(0.1);
                    train.setStatus("REROUTED");
                } else {
                    train.setStatus("DELAYED");
                }
                train.setDelayMinutes(plan.getEstimatedDelayMinutes());
                trainRepository.save(train);
            });
        }

        // Mark incident as RESOLVED
        incidentRepository.findById(plan.getIncidentId()).ifPresent(inc -> {
            inc.setStatus(Incident.IncidentStatus.RESOLVED);
            incidentRepository.save(inc);
        });

        return plan;
    }

    private List<Train> findAffectedTrains(List<Train> trains, String src, String dest) {
        List<Train> affected = new ArrayList<>();
        for (Train t : trains) {
            List<String> route = t.getRouteStations();
            if (route != null && (route.contains(src) || route.contains(dest))) {
                affected.add(t);
            }
        }
        return affected;
    }
}
