
package com.krikbuzz.ai;

import com.krikbuzz.match.Ball;
import com.krikbuzz.websocket.MatchWebSocketHandler;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class CommentaryAsyncService {

    private final GeminiCommentaryService geminiService;
    private final MatchWebSocketHandler webSocketHandler;

    public CommentaryAsyncService(
            GeminiCommentaryService geminiService,
            MatchWebSocketHandler webSocketHandler) {

        this.geminiService = geminiService;
        this.webSocketHandler = webSocketHandler;
    }

    @Async
    public void generateCommentary(Ball ball) {

        String team = ball.getInnings() == 1
                ? "India"
                : "Australia";

        String commentary = geminiService.generateCommentary(
                team,
                ball.getRuns(),
                ball.isWicket(),
                ball.getInnings(),
                ball.getOverNumber(),
                ball.getBallInOver()
        );

        webSocketHandler.broadcastCommentary(
                ball.getMatchId(),
                ball.getSeq(),
                commentary
        );

        System.out.println(
                "AI Commentary for ball " + ball.getSeq()
                        + ": " + commentary
        );
    }
}
