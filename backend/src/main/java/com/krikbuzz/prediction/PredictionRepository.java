
package com.krikbuzz.prediction;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PredictionRepository
        extends JpaRepository<Prediction, Long> {

    Optional<Prediction>
    findByUserIdAndMatchIdAndMatchCycleAndInningsAndOverNumber(
            Long userId,
            String matchId,
            int matchCycle,
            int innings,
            int overNumber
    );

    List<Prediction>
    findByMatchIdAndMatchCycleAndInningsAndOverNumber(
            String matchId,
            int matchCycle,
            int innings,
            int overNumber
    );

    List<Prediction> findByMatchId(String matchId);

    List<Prediction> findByMatchIdAndMatchCycle(
            String matchId,
            int matchCycle
    );
}
