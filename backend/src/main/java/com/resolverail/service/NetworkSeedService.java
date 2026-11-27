package com.resolverail.service;

import com.resolverail.model.Station;
import com.resolverail.model.Track;
import com.resolverail.model.Train;
import com.resolverail.repository.StationRepository;
import com.resolverail.repository.TrackRepository;
import com.resolverail.repository.TrainRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class NetworkSeedService implements CommandLineRunner {

    private final StationRepository stationRepository;
    private final TrackRepository trackRepository;
    private final TrainRepository trainRepository;

    public NetworkSeedService(StationRepository stationRepository,
                              TrackRepository trackRepository,
                              TrainRepository trainRepository) {
        this.stationRepository = stationRepository;
        this.trackRepository = trackRepository;
        this.trainRepository = trainRepository;
    }

    @Override
    public void run(String... args) {
        if (stationRepository.count() > 0) return;

        // Seed 10 Northern Railway Corridor Stations with schematic coordinates (1000x500)
        stationRepository.saveAll(List.of(
                new Station("NDLS", "New Delhi", 28.6419, 77.2194, 16, 100, 250),
                new Station("GZB", "Ghaziabad Jn", 28.6692, 77.4538, 6, 240, 250),
                new Station("MTC", "Meerut City", 28.9845, 77.7064, 5, 290, 110),
                new Station("SRE", "Saharanpur Jn", 29.9640, 77.5460, 6, 460, 70),
                new Station("HPU", "Hapur Jn", 28.7306, 77.7759, 4, 390, 200),
                new Station("MB", "Moradabad Jn", 28.8386, 78.7733, 7, 560, 170),
                new Station("BE", "Bareilly Jn", 28.3670, 79.4304, 6, 740, 180),
                new Station("ALJN", "Aligarh Jn", 27.8974, 78.0880, 7, 370, 370),
                new Station("CNB", "Kanpur Central", 26.4499, 80.3319, 10, 650, 410),
                new Station("LKO", "Lucknow Charbagh", 26.8318, 80.9191, 9, 890, 270)
        ));

        // Seed Tracks (Northern Corridor + Alternate Southern Corridor)
        trackRepository.saveAll(List.of(
                new Track("NDLS", "GZB", 26, 25, 4),
                new Track("GZB", "HPU", 36, 30, 2),
                new Track("HPU", "MB", 104, 75, 2),
                new Track("MB", "BE", 90, 65, 2),
                new Track("BE", "LKO", 235, 160, 2),
                // Northern Bypass
                new Track("GZB", "MTC", 47, 40, 2),
                new Track("MTC", "SRE", 114, 85, 2),
                new Track("SRE", "MB", 192, 135, 2),
                // Southern Alternate Corridor (NDLS -> GZB -> ALJN -> CNB -> LKO)
                new Track("GZB", "ALJN", 106, 70, 4),
                new Track("ALJN", "CNB", 309, 185, 4),
                new Track("CNB", "LKO", 74, 55, 3),
                // Cross-link
                new Track("ALJN", "BE", 168, 120, 2)
        ));

        // Seed 6 Active Trains
        trainRepository.saveAll(List.of(
                new Train("12004", "Lucknow Swarna Shatabdi", Train.TrainCategory.SHATABDI, 1,
                        List.of("NDLS", "GZB", "ALJN", "CNB", "LKO"), 1),
                new Train("12429", "Lucknow AC Superfast", Train.TrainCategory.SUPERFAST, 2,
                        List.of("NDLS", "GZB", "HPU", "MB", "BE", "LKO"), 3),
                new Train("22426", "Ayodhya Vande Bharat", Train.TrainCategory.VANDE_BHARAT, 1,
                        List.of("NDLS", "GZB", "MB", "BE", "LKO"), 2),
                new Train("14206", "Delhi-Faizabad Express", Train.TrainCategory.EXPRESS, 3,
                        List.of("NDLS", "GZB", "HPU", "MB", "BE", "LKO"), 4),
                new Train("12232", "Chandigarh-LKO Express", Train.TrainCategory.SUPERFAST, 2,
                        List.of("SRE", "MB", "BE", "LKO"), 5),
                new Train("DFC-402", "Eastern Freight Express", Train.TrainCategory.FREIGHT, 5,
                        List.of("GZB", "ALJN", "CNB"), 6)
        ));
    }
}
