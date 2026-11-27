package com.resolverail.service;

import com.resolverail.model.Station;
import com.resolverail.model.Train;
import com.resolverail.repository.StationRepository;
import com.resolverail.repository.TrainRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ConflictDetectionService {

    private final TrainRepository trainRepository;
    private final StationRepository stationRepository;

    public ConflictDetectionService(TrainRepository trainRepository, StationRepository stationRepository) {
        this.trainRepository = trainRepository;
        this.stationRepository = stationRepository;
    }

    public record ConflictAlert(
            String id,
            String type,
            String severity,
            String location,
            List<String> involvedTrains,
            String description,
            String suggestedAction
    ) {}

    public List<ConflictAlert> detectLiveConflicts() {
        List<Train> trains = trainRepository.findAll();
        List<Station> stations = stationRepository.findAll();
        List<ConflictAlert> alerts = new ArrayList<>();

        // 1. Platform conflict detection: multiple trains targeting same station & same platform
        Map<String, List<Train>> stationPlatformMap = new HashMap<>();
        for (Train t : trains) {
            String key = t.getNextStationCode() + "-PF" + t.getAssignedPlatform();
            stationPlatformMap.computeIfAbsent(key, k -> new ArrayList<>()).add(t);
        }

        for (Map.Entry<String, List<Train>> entry : stationPlatformMap.entrySet()) {
            if (entry.getValue().size() > 1) {
                List<String> trainNums = entry.getValue().stream().map(Train::getTrainNumber).toList();
                String stationCode = entry.getValue().get(0).getNextStationCode();
                int pf = entry.getValue().get(0).getAssignedPlatform();
                alerts.add(new ConflictAlert(
                        "CONF-" + entry.getKey(),
                        "PLATFORM_CONFLICT",
                        "HIGH",
                        stationCode + " (Platform " + pf + ")",
                        trainNums,
                        "Multiple trains (" + String.join(", ", trainNums) + ") converging on Platform " + pf + " at " + stationCode,
                        "Reassign lower-priority train to alternate platform"
                ));
            }
        }

        // 2. Track headway / cascading delay risk
        for (Train t : trains) {
            if (t.getDelayMinutes() >= 30) {
                alerts.add(new ConflictAlert(
                        "CASCADE-" + t.getTrainNumber(),
                        "CASCADING_DELAY_RISK",
                        t.getDelayMinutes() >= 60 ? "CRITICAL" : "MEDIUM",
                        t.getCurrentStationCode() + " → " + t.getNextStationCode(),
                        List.of(t.getTrainNumber()),
                        t.getTrainName() + " (" + t.getTrainNumber() + ") delayed by " + t.getDelayMinutes() + "m; threatens downstream slot at " + t.getNextStationCode(),
                        "Prioritize signal clearance or execute alternate corridor"
                ));
            }
        }

        return alerts;
    }

    public Map<String, Object> getAnalyticsSummary() {
        List<Train> trains = trainRepository.findAll();
        long onTimeCount = trains.stream().filter(t -> t.getDelayMinutes() == 0 && !"HELD".equals(t.getStatus())).count();
        double onTimePercent = trains.isEmpty() ? 100.0 : Math.round((onTimeCount * 1000.0) / trains.size()) / 10.0;
        int maxDelay = trains.stream().mapToInt(Train::getDelayMinutes).max().orElse(0);
        double avgDelay = trains.stream().mapToInt(Train::getDelayMinutes).average().orElse(0.0);

        return Map.of(
                "totalTrains", trains.size(),
                "onTimeCount", onTimeCount,
                "onTimePercentage", onTimePercent,
                "maxDelayMinutes", maxDelay,
                "avgDelayMinutes", Math.round(avgDelay * 10.0) / 10.0,
                "activeConflicts", detectLiveConflicts().size()
        );
    }
}
