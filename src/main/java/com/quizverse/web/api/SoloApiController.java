package com.quizverse.web.api;

import com.quizverse.dto.SoloStartRequest;
import com.quizverse.game.AnswerFeedback;
import com.quizverse.game.QuestionView;
import com.quizverse.service.SoloGameService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Solo game REST API.
 * <pre>
 * POST /api/solo/start              -> start a game
 * GET  /api/solo/{id}/question      -> current question (no correct answer!)
 * POST /api/solo/{id}/answer        -> {"optionId": 12} or {"optionId": null} on timeout
 * </pre>
 */
@RestController
@RequestMapping("/api/solo")
public class SoloApiController {

    public record AnswerRequest(Long optionId) {
    }

    private final SoloGameService soloGames;

    public SoloApiController(SoloGameService soloGames) {
        this.soloGames = soloGames;
    }

    @PostMapping("/start")
    public Map<String, Object> start(@RequestBody SoloStartRequest request,
                                     @AuthenticationPrincipal UserDetails principal) {
        var game = soloGames.start(principal.getUsername(), request);
        return Map.of("gameId", game.getId(), "title", game.getTitle(),
                "totalQuestions", game.getTotalQuestions(), "timeLimitSeconds", game.getTimeLimitSeconds());
    }

    @GetMapping("/{gameId}/question")
    public QuestionView question(@PathVariable String gameId, @AuthenticationPrincipal UserDetails principal) {
        return soloGames.currentQuestion(gameId, principal.getUsername());
    }

    @PostMapping("/{gameId}/answer")
    public AnswerFeedback answer(@PathVariable String gameId, @RequestBody AnswerRequest request,
                                 @AuthenticationPrincipal UserDetails principal) {
        return soloGames.answer(gameId, principal.getUsername(), request.optionId());
    }
}
