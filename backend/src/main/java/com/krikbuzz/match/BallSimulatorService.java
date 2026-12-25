
package com.krikbuzz.match;

import java.util.List;
import java.util.Random;

import com.krikbuzz.ai.CommentaryAsyncService;
import com.krikbuzz.prediction.PredictionScoringService;
import com.krikbuzz.websocket.MatchWebSocketHandler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BallSimulatorService {

    private final BallRepository ballRepository;
    private final MatchWebSocketHandler webSocketHandler;
    private final CommentaryAsyncService commentaryService;
    private final PredictionScoringService scoringService;

    private final Random random = new Random();

    public BallSimulatorService(
            BallRepository ballRepository,
            MatchWebSocketHandler webSocketHandler,
            CommentaryAsyncService commentaryService,
            PredictionScoringService scoringService) {

        this.ballRepository = ballRepository;
        this.webSocketHandler = webSocketHandler;
        this.commentaryService = commentaryService;
        this.scoringService = scoringService;
    }

    @Scheduled(fixedRate = 3000)
    @Transactional
    public void generateBall() {

        String matchId = "demo";

        Ball lastBall = ballRepository
                .findTopByMatchIdOrderBySeqDesc(matchId)
                .orElse(null);

        int cycle = 1;
        int innings = 1;

        if (lastBall != null) {
            cycle = lastBall.getMatchCycle();
            innings = lastBall.getInnings();
        }

        List<Ball> balls =
                ballRepository.findByMatchIdAndMatchCycleOrderBySeqAsc(
                        matchId, cycle
                );

        int legalBalls = 0;
        int wickets = 0;

        Ball lastDeliveryInInnings = null;

        for (Ball ball : balls) {

            if (ball.getInnings() == innings) {

                if (ball.isLegalDelivery()) {
                    legalBalls++;
                }

                if (ball.isWicket()) {
                    wickets++;
                }

                lastDeliveryInInnings = ball;
            }
        }

        // Check whether the current innings has ended.
        if (legalBalls >= 120 || wickets >= 10) {

            scoringService.scoreInningsEnd(
                    matchId, cycle, innings
            );

            if (innings == 1) {

                innings = 2;
                legalBalls = 0;
                wickets = 0;
                lastDeliveryInInnings = null;

                System.out.println("FIRST INNINGS COMPLETED!");
                System.out.println("SECOND INNINGS STARTED!");

            } else {

                cycle++;
                innings = 1;
                legalBalls = 0;
                wickets = 0;
                lastDeliveryInInnings = null;

                System.out.println("BOTH INNINGS COMPLETED!");
                System.out.println("STARTING MATCH CYCLE " + cycle);
            }
        }

        // Determine whether the next delivery is a free hit.
        boolean freeHit = lastDeliveryInInnings != null
                && "NB".equalsIgnoreCase(
                        lastDeliveryInInnings.getExtraType()
                );

        // Calculate over and legal-ball position.
        int overNumber = (legalBalls / 6) + 1;
        int ballInOver = (legalBalls % 6) + 1;

        // Generate an occasional no-ball.
        boolean noBall = random.nextInt(30) == 0;

        int[] possibleRuns = {0, 1, 2, 3, 4, 6};

        int runsBat = noBall
                ? 0
                : possibleRuns[random.nextInt(possibleRuns.length)];

        int extras = noBall ? 1 : 0;

        int totalRuns = runsBat + extras;

        // A randomly generated wicket cannot occur on a free hit.
        boolean wicket = !freeHit
                && random.nextInt(12) == 0;

        Ball ball = new Ball();

        ball.setMatchId(matchId);
        ball.setSeq(ballRepository.countByMatchId(matchId) + 1);
        ball.setMatchCycle(cycle);
        ball.setInnings(innings);
        ball.setOverNumber(overNumber);
        ball.setBallInOver(ballInOver);

        ball.setRuns(totalRuns);
        ball.setRunsBat(runsBat);
        ball.setExtras(extras);

        ball.setWicket(wicket);
        ball.setLegalDelivery(!noBall);
        ball.setFreeHit(freeHit);

        ball.setExtraType(noBall ? "NB" : "NONE");

        Ball savedBall = ballRepository.saveAndFlush(ball);

        // Broadcast the delivery.
        webSocketHandler.broadcast(savedBall);

        // Generate AI commentary asynchronously.
        commentaryService.generateCommentary(savedBall);

        // Score only after six legal deliveries.
        if (ballInOver == 6 && !noBall) {

            scoringService.scoreCompletedOver(
                    matchId,
                    cycle,
                    innings,
                    overNumber
            );
        }

        System.out.println(
                "Cycle " + cycle
                        + " | Innings " + innings
                        + " | Ball " + savedBall.getSeq()
                        + " | Over " + overNumber + "." + ballInOver
                        + " | Runs: " + totalRuns
                        + (noBall ? " | NO BALL!" : "")
                        + (freeHit ? " | FREE HIT" : "")
                        + (wicket ? " | WICKET!" : "")
        );
    }
}
