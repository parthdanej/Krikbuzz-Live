package com.krikbuzz.live.repository;

import com.krikbuzz.live.entity.Ball;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BallRepository extends JpaRepository<Ball, UUID> {

    List<Ball> findByMatchIdOrderBySequenceNumberAsc(UUID matchId);

    List<Ball> findByMatchIdAndSequenceNumberGreaterThanOrderBySequenceNumberAsc(UUID matchId, long sequenceNumber);

    List<Ball> findByMatchIdAndInningsNumberOrderBySequenceNumberAsc(UUID matchId, int inningsNumber);

    boolean existsByMatchIdAndInningsNumberAndOverNumber(UUID matchId, int inningsNumber, int overNumber);

    Optional<Ball> findTopByMatchIdOrderBySequenceNumberDesc(UUID matchId);
}