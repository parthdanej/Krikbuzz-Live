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
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "balls", uniqueConstraints =
        @UniqueConstraint(name = "uk_balls_match_sequence", columnNames = {"match_id", "sequence_number"}))
public class Ball {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @NotNull
    @Min(1)
    @Column(name = "sequence_number", nullable = false)
    private Long sequenceNumber;

    @NotNull
    @Min(1)
    @Column(name = "innings_number", nullable = false)
    private Integer inningsNumber;

    @NotNull
    @Min(0)
    @Column(name = "over_number", nullable = false)
    private Integer overNumber;

    @NotNull
    @Min(1)
    @Column(name = "ball_number", nullable = false)
    private Integer ballNumber;

    @Size(max = 100)
    @Column(length = 100)
    private String batsman;

    @Size(max = 100)
    @Column(length = 100)
    private String bowler;

    @NotNull
    @Min(0)
    @Column(name = "runs_scored", nullable = false)
    private Integer runsScored = 0;

    @NotNull
    @Min(0)
    @Column(nullable = false)
    private Integer extras = 0;

    @NotNull
    @Column(nullable = false)
    private Boolean wicket = false;

    @NotNull
    @Column(name = "legal_delivery", nullable = false, columnDefinition = "boolean default true")
    private Boolean legalDelivery = true;

    @Enumerated(jakarta.persistence.EnumType.STRING)
    @Column(name = "extra_type", length = 16)
    private ExtraType extraType = ExtraType.NONE;

    @Size(max = 1000)
    @Column(length = 1000)
    private String commentary;

    @NotNull
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Ball() {
    }

    public Ball(Match match, Long sequenceNumber, Integer inningsNumber, Integer overNumber, Integer ballNumber) {
        this.match = match;
        this.sequenceNumber = sequenceNumber;
        this.inningsNumber = inningsNumber;
        this.overNumber = overNumber;
        this.ballNumber = ballNumber;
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

    public Match getMatch() {
        return match;
    }

    public void setMatch(Match match) {
        this.match = match;
    }

    public Long getSequenceNumber() {
        return sequenceNumber;
    }

    public void setSequenceNumber(Long sequenceNumber) {
        this.sequenceNumber = sequenceNumber;
    }

    public Integer getInningsNumber() {
        return inningsNumber;
    }

    public void setInningsNumber(Integer inningsNumber) {
        this.inningsNumber = inningsNumber;
    }

    public Integer getOverNumber() {
        return overNumber;
    }

    public void setOverNumber(Integer overNumber) {
        this.overNumber = overNumber;
    }

    public Integer getBallNumber() {
        return ballNumber;
    }

    public void setBallNumber(Integer ballNumber) {
        this.ballNumber = ballNumber;
    }

    public String getBatsman() {
        return batsman;
    }

    public void setBatsman(String batsman) {
        this.batsman = batsman;
    }

    public String getBowler() {
        return bowler;
    }

    public void setBowler(String bowler) {
        this.bowler = bowler;
    }

    public Integer getRunsScored() {
        return runsScored;
    }

    public void setRunsScored(Integer runsScored) {
        this.runsScored = runsScored;
    }

    public Integer getExtras() {
        return extras;
    }

    public void setExtras(Integer extras) {
        this.extras = extras;
    }

    public Boolean getWicket() {
        return wicket;
    }

    public void setWicket(Boolean wicket) {
        this.wicket = wicket;
    }

    public Boolean getLegalDelivery() {
        return legalDelivery;
    }

    public void setLegalDelivery(Boolean legalDelivery) {
        this.legalDelivery = legalDelivery;
    }

    public ExtraType getExtraType() {
        return extraType;
    }

    public void setExtraType(ExtraType extraType) {
        this.extraType = extraType;
    }

    public String getCommentary() {
        return commentary;
    }

    public void setCommentary(String commentary) {
        this.commentary = commentary;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}