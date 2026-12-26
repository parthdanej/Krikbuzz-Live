package com.krikbuzz.live.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "predictions", uniqueConstraints = @UniqueConstraint(
        name = "uk_predictions_user_match_innings_over",
        columnNames = {"user_id", "match_id", "innings_number", "over_number"}))
public class Prediction {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @NotNull
    @Min(1)
    @Column(name = "over_number", nullable = false)
    private Integer overNumber;

    @NotNull
    @Min(1)
    @Column(name = "innings_number", nullable = false, columnDefinition = "integer not null default 1")
    private Integer inningsNumber;

    @NotNull
    @Enumerated(jakarta.persistence.EnumType.STRING)
    @Column(name = "runs_bucket", nullable = false, length = 16,
            columnDefinition = "varchar(16) not null default 'ZERO_TO_FIVE'")
    private RunsBucket runsBucket;

    @NotNull
    @Column(nullable = false)
    private Integer points = 0;

    @NotNull
    @Column(nullable = false, columnDefinition = "boolean not null default false")
    private Boolean settled = false;

    @NotNull
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Prediction() {
    }

    public Prediction(User user, Match match, Integer inningsNumber, Integer overNumber, RunsBucket runsBucket) {
        this.user = user;
        this.match = match;
        this.inningsNumber = inningsNumber;
        this.overNumber = overNumber;
        this.runsBucket = runsBucket;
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

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Match getMatch() {
        return match;
    }

    public void setMatch(Match match) {
        this.match = match;
    }

    public Integer getOverNumber() {
        return overNumber;
    }

    public void setOverNumber(Integer overNumber) {
        this.overNumber = overNumber;
    }

    public Integer getInningsNumber() {
        return inningsNumber;
    }

    public void setInningsNumber(Integer inningsNumber) {
        this.inningsNumber = inningsNumber;
    }

    public RunsBucket getRunsBucket() {
        return runsBucket;
    }

    public void setRunsBucket(RunsBucket runsBucket) {
        this.runsBucket = runsBucket;
    }

    public Integer getPoints() {
        return points;
    }

    public void setPoints(Integer points) {
        this.points = points;
    }

    public Boolean getSettled() {
        return settled;
    }

    public void setSettled(Boolean settled) {
        this.settled = settled;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}