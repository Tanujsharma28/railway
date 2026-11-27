package com.resolverail.repository;

import com.resolverail.model.Track;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TrackRepository extends JpaRepository<Track, Long> {
    List<Track> findBySourceCodeAndDestinationCode(String sourceCode, String destinationCode);
}
