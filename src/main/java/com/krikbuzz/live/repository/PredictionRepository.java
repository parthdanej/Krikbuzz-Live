package com.krikbuzz.live.repository;

import com.krikbuzz.live.entity.Prediction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PredictionRepository extends JpaRepository<Prediction, UUID> {

    Optional<Prediction> findByUserIdAndMatchIdAndInningsNumberAndOverNumber(
            UUID userId, UUID matchId, int inningsNumber, int overNumber);

    List<Prediction> findByMatchIdAndInningsNumberAndOverNumberAndSettledFalse(
            UUID matchId, int inningsNumber, int overNumber);

    @Query("select prediction from Prediction prediction join fetch prediction.user "
            + "where prediction.match.id = :matchId")
    List<Prediction> findByMatchIdWithUser(@Param("matchId") UUID matchId);

    List<Prediction> findByUserIdOrderByCreatedAtDesc(UUID userId);
}