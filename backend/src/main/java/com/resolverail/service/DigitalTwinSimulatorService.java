package com.resolverail.service;

import com.resolverail.model.Track;
import com.resolverail.model.Train;
import com.resolverail.repository.TrackRepository;
import com.resolverail.repository.TrainRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class DigitalTwinSimulatorService {

    private final TrainRepository trainRepository;
    private final TrackRepository trackRepository;
    private final SimpMessagingTemplate messagingTemplate;

    private final AtomicBoolean running = new AtomicBoolean(true);
    private final AtomicInteger speedMultiplier = new AtomicInteger(1);

    public DigitalTwinSimulatorService(TrainRepository trainRepository,
                                       TrackRepository trackRepository,
                                       SimpMessagingTemplate messagingTemplate) {
        this.trainRepository = trainRepository;
        this.trackRepository = trackRepository;
        this.messagingTemplate = messagingTemplate;
    }

    public boolean isRunning() {
        return running.get();
    }

    public void setRunning(boolean state) {
        running.set(state);
    }

    public int getSpeedMultiplier() {
        return speedMultiplier.get();
    }

    public void setSpeedMultiplier(int speed) {
        speedMultiplier.set(Math.max(1, Math.min(5, speed)));
    }

    @Scheduled(fixedRate = 2000)
    public void tick() {
        if (!running.get()) return;

        List<Train> trains = trainRepository.findAll();
        List<Track> tracks = trackRepository.findAll();
        double step = 0.08 * speedMultiplier.get();

        for (Train train : trains) {
            List<String> route = train.getRouteStations();
            if (route == null || route.size() < 2) continue;

            if (train.getCurrentRouteIndex() >= route.size() - 1) {
                // Loop back for continuous demo simulation
                train.setCurrentRouteIndex(0);
                train.setSegmentProgress(0.0);
                train.setStatus("ON_TIME");
                train.setDelayMinutes(0);
                continue;
            }

            String curr = train.getCurrentStationCode();
            String next = train.getNextStationCode();

            boolean blocked = tracks.stream().anyMatch(t ->
                    t.getStatus() == Track.TrackStatus.BLOCKED &&
                    ((t.getSourceCode().equals(curr) && t.getDestinationCode().equals(next)) ||
                     (t.getSourceCode().equals(next) && t.getDestinationCode().equals(curr))));

            if (blocked) {
                train.setStatus("HELD");
                train.setDelayMinutes(train.getDelayMinutes() + 2);
            } else {
                double progress = train.getSegmentProgress() + step;
                if (progress >= 1.0) {
                    train.setCurrentRouteIndex(train.getCurrentRouteIndex() + 1);
                    train.setSegmentProgress(0.0);
                } else {
                    train.setSegmentProgress(progress);
                }
                if ("HELD".equals(train.getStatus())) {
                    train.setStatus("ON_TIME");
                }
            }
        }

        trainRepository.saveAll(trains);
        messagingTemplate.convertAndSend("/topic/train-updates", trains);
    }
}
