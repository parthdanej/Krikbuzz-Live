package com.krikbuzz.live.repository;

import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.entity.MatchStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MatchRepository extends JpaRepository<Match, UUID> {

    Optional<Match> findByMatchKey(String matchKey);

    List<Match> findByStatusOrderByStartedAtDesc(MatchStatus status);

    List<Match> findAllByOrderByCreatedAtDesc();

    List<Match> findBySimulationEnabledTrue();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select match from Match match where match.matchKey = :matchKey")
    Optional<Match> findByMatchKeyForUpdate(@Param("matchKey") String matchKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select match from Match match where match.id = :id")
    Optional<Match> findByIdForUpdate(@Param("id") java.util.UUID id);
}