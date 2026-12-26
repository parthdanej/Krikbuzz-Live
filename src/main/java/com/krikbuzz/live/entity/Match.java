package com.krikbuzz.live.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "matches", uniqueConstraints =
        @UniqueConstraint(name = "uk_matches_match_key", columnNames = "match_key"))
public class Match {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @NotBlank
    @Size(max = 64)
    @Column(name = "match_key", nullable = false, length = 64)
    private String matchKey;

    @NotBlank
    @Size(max = 100)
    @Column(name = "home_team", nullable = false, length = 100)
    private String homeTeam;

    @NotBlank
    @Size(max = 100)
    @Column(name = "away_team", nullable = false, length = 100)
    private String awayTeam;

    @Size(max = 160)
    @Column(length = 160)
    private String venue;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private MatchStatus status = MatchStatus.SCHEDULED;

    private Instant startedAt;

    @NotNull
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "simulation_enabled", nullable = false, columnDefinition = "boolean default false")
    private boolean simulationEnabled;

    protected Match() {
    }

    public Match(String matchKey, String homeTeam, String awayTeam) {
        this.matchKey = matchKey;
        this.homeTeam = homeTeam;
        this.awayTeam = awayTeam;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public String getMatchKey() {
        return matchKey;
    }

    public void setMatchKey(String matchKey) {
        this.matchKey = matchKey;
    }

    public String getHomeTeam() {
        return homeTeam;
    }

    public void setHomeTeam(String homeTeam) {
        this.homeTeam = homeTeam;
    }

    public String getAwayTeam() {
        return awayTeam;
    }

    public void setAwayTeam(String awayTeam) {
        this.awayTeam = awayTeam;
    }

    public String getVenue() {
        return venue;
    }

    public void setVenue(String venue) {
        this.venue = venue;
    }

    public MatchStatus getStatus() {
        return status;
    }

    public void setStatus(MatchStatus status) {
        this.status = status;
    }

    public boolean isSimulationEnabled() {
        return simulationEnabled;
    }

    public void setSimulationEnabled(boolean simulationEnabled) {
        this.simulationEnabled = simulationEnabled;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}