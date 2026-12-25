
package com.krikbuzz.match;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BallRepository extends JpaRepository<Ball, Long> {

    List<Ball> findByMatchIdOrderBySeqAsc(String matchId);

    List<Ball> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
        String matchId, long seq
    );

    long countByMatchId(String matchId);

    Optional<Ball> findTopByMatchIdOrderBySeqDesc(String matchId);

    List<Ball> findByMatchIdAndMatchCycleOrderBySeqAsc(
        String matchId, int matchCycle
    );

    long countByMatchIdAndMatchCycle(String matchId, int matchCycle);
}
