package com.quizverse.ws;

import com.quizverse.game.GameEngine;
import com.quizverse.game.RoomState;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.Map;

/**
 * STOMP endpoints for multiplayer (client sends to {@code /app/room/{code}/...}).
 * The authenticated {@link Principal} comes from the HTTP session used for the WebSocket handshake,
 * so players cannot act on behalf of somebody else.
 */
@Controller
public class GameSocketController {

    public record AnswerMessage(Long optionId) {
    }

    private final GameEngine engine;
    private final RoomSessionTracker tracker;

    public GameSocketController(GameEngine engine, RoomSessionTracker tracker) {
        this.engine = engine;
        this.tracker = tracker;
    }

    /** Called right after the client subscribed to the room topic. Replies with the full room state. */
    @MessageMapping("/room/{code}/connect")
    @SendToUser(destinations = "/queue/room-state", broadcast = false)
    public RoomState connect(@DestinationVariable String code, Principal principal,
                             SimpMessageHeaderAccessor headers) {
        String roomCode = code.toUpperCase();
        if (tracker.register(headers.getSessionId(), roomCode, principal.getName())) {
            return engine.connect(roomCode, principal.getName());
        }
        // same socket re-requested the state (e.g. after a hiccup): don't count a second connection
        return engine.state(roomCode);
    }

    @MessageMapping("/room/{code}/start")
    public void start(@DestinationVariable String code, Principal principal) {
        engine.start(code.toUpperCase(), principal.getName());
    }

    @MessageMapping("/room/{code}/answer")
    public void answer(@DestinationVariable String code, @Payload AnswerMessage message, Principal principal) {
        engine.answer(code.toUpperCase(), principal.getName(), message.optionId());
    }

    @MessageMapping("/room/{code}/leave")
    public void leave(@DestinationVariable String code, Principal principal, SimpMessageHeaderAccessor headers) {
        tracker.remove(headers.getSessionId());
        engine.leave(code.toUpperCase(), principal.getName());
    }

    @MessageExceptionHandler
    @SendToUser(destinations = "/queue/errors", broadcast = false)
    public Map<String, String> handleError(RuntimeException ex) {
        return Map.of("error", ex.getMessage() == null ? "Something went wrong" : ex.getMessage());
    }
}
