package com.resolverail.service;

import com.resolverail.model.Track;
import com.resolverail.repository.TrackRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class RouteFinderService {

    private final TrackRepository trackRepository;

    public RouteFinderService(TrackRepository trackRepository) {
        this.trackRepository = trackRepository;
    }

    public record RouteResult(List<String> path, int totalMinutes, double totalDistanceKm, boolean found) {}

    /**
     * Dijkstra's algorithm to find the fastest operational path between source and destination,
     * avoiding any BLOCKED tracks.
     */
    public RouteResult findShortestOperationalRoute(String startCode, String endCode) {
        List<Track> allTracks = trackRepository.findAll();
        Map<String, List<Track>> adjacency = new HashMap<>();

        for (Track track : allTracks) {
            if (track.getStatus() == Track.TrackStatus.BLOCKED) {
                continue;
            }
            adjacency.computeIfAbsent(track.getSourceCode(), k -> new ArrayList<>()).add(track);
            // Bidirectional railway corridor support
            Track reverse = new Track(track.getDestinationCode(), track.getSourceCode(),
                    track.getDistanceKm(), track.getTravelTimeMinutes(), track.getCapacity());
            reverse.setStatus(track.getStatus());
            adjacency.computeIfAbsent(track.getDestinationCode(), k -> new ArrayList<>()).add(reverse);
        }

        Map<String, Integer> distMinutes = new HashMap<>();
        Map<String, Double> distKm = new HashMap<>();
        Map<String, String> prev = new HashMap<>();
        PriorityQueue<String> pq = new PriorityQueue<>(Comparator.comparingInt(c -> distMinutes.getOrDefault(c, Integer.MAX_VALUE)));

        distMinutes.put(startCode, 0);
        distKm.put(startCode, 0.0);
        pq.add(startCode);

        while (!pq.isEmpty()) {
            String current = pq.poll();
            if (current.equals(endCode)) break;

            int currentMin = distMinutes.getOrDefault(current, Integer.MAX_VALUE);
            for (Track edge : adjacency.getOrDefault(current, Collections.emptyList())) {
                int weight = edge.getTravelTimeMinutes();
                if (edge.getStatus() == Track.TrackStatus.CONGESTED) {
                    weight += 15; // Congestion penalty
                }
                int newMin = currentMin + weight;
                if (newMin < distMinutes.getOrDefault(edge.getDestinationCode(), Integer.MAX_VALUE)) {
                    distMinutes.put(edge.getDestinationCode(), newMin);
                    distKm.put(edge.getDestinationCode(), distKm.getOrDefault(current, 0.0) + edge.getDistanceKm());
                    prev.put(edge.getDestinationCode(), current);
                    pq.remove(edge.getDestinationCode());
                    pq.add(edge.getDestinationCode());
                }
            }
        }

        if (!prev.containsKey(endCode) && !startCode.equals(endCode)) {
            return new RouteResult(Collections.emptyList(), Integer.MAX_VALUE, 0.0, false);
        }

        LinkedList<String> path = new LinkedList<>();
        String step = endCode;
        while (step != null) {
            path.addFirst(step);
            step = prev.get(step);
        }
        return new RouteResult(path, distMinutes.getOrDefault(endCode, 0), distKm.getOrDefault(endCode, 0.0), true);
    }
}
