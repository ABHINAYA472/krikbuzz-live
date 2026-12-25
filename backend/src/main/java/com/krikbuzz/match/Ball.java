
package com.krikbuzz.match;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "match_balls",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"match_id", "seq"})
    }
)
public class Ball {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "match_id", nullable = false)
    private String matchId;

    private long seq;

    @Column(name = "match_cycle")
    private int matchCycle = 1;

    private int innings;
    private int overNumber;
    private int ballInOver;

    private int runs;

    private int runsBat;

    private int extras;

    private boolean wicket;

    private boolean legalDelivery;

    private boolean freeHit;

    private String extraType;

    private LocalDateTime createdAt;

    public Ball() {
    }

    public Long getId() {
        return id;
    }

    public String getMatchId() {
        return matchId;
    }

    public void setMatchId(String matchId) {
        this.matchId = matchId;
    }

    public long getSeq() {
        return seq;
    }

    public void setSeq(long seq) {
        this.seq = seq;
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

    public int getBallInOver() {
        return ballInOver;
    }

    public void setBallInOver(int ballInOver) {
        this.ballInOver = ballInOver;
    }

    public int getRuns() {
        return runs;
    }

    public void setRuns(int runs) {
        this.runs = runs;
    }

    public int getRunsBat() {
        return runsBat;
    }

    public void setRunsBat(int runsBat) {
        this.runsBat = runsBat;
    }

    public int getExtras() {
        return extras;
    }

    public void setExtras(int extras) {
        this.extras = extras;
    }

    public boolean isWicket() {
        return wicket;
    }

    public void setWicket(boolean wicket) {
        this.wicket = wicket;
    }

    public boolean isLegalDelivery() {
        return legalDelivery;
    }

    public void setLegalDelivery(boolean legalDelivery) {
        this.legalDelivery = legalDelivery;
    }

    public boolean isFreeHit() {
        return freeHit;
    }

    public void setFreeHit(boolean freeHit) {
        this.freeHit = freeHit;
    }

    public String getExtraType() {
        return extraType;
    }

    public void setExtraType(String extraType) {
        this.extraType = extraType;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @PrePersist
    public void setCreatedAt() {
        this.createdAt = LocalDateTime.now();
    }
}
