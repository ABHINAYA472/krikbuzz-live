
package com.krikbuzz.prediction;

import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(
    name = "predictions",
    uniqueConstraints = {
        @UniqueConstraint(
            columnNames = {
                "user_id",
                "match_id",
                "match_cycle",
                "innings",
                "over_number"
            }
        )
    }
)
public class Prediction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "match_id", nullable = false)
    private String matchId;

    @Column(name = "match_cycle", nullable = false)
    private int matchCycle;

    @Column(nullable = false)
    private int innings;

    @Column(name = "over_number", nullable = false)
    private int overNumber;

    @Column(nullable = false)
    private String bucket;

    private Integer points;

    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getMatchId() {
        return matchId;
    }

    public void setMatchId(String matchId) {
        this.matchId = matchId;
    }

    public int getMatchCycle() {
        return matchCycle;
    }

    public void setMatchCycle(int matchCycle) {
        this.matchCycle = matchCycle;
    }

    public int getInnings() {
        return innings;
    }

    public void setInnings(int innings) {
        this.innings = innings;
    }

    public int getOverNumber() {
        return overNumber;
    }

    public void setOverNumber(int overNumber) {
        this.overNumber = overNumber;
    }

    public String getBucket() {
        return bucket;
    }

    public void setBucket(String bucket) {
        this.bucket = bucket;
    }

    public Integer getPoints() {
        return points;
    }

    public void setPoints(Integer points) {
        this.points = points;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
