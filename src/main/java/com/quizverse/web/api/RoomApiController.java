package com.quizverse.web.api;

import com.quizverse.dto.CreateRoomRequest;
import com.quizverse.dto.RoomSummary;
import com.quizverse.game.RoomState;
import com.quizverse.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Multiplayer room REST API (real-time gameplay itself runs over WebSocket). */
@RestController
@RequestMapping("/api/rooms")
public class RoomApiController {

    private final RoomService rooms;

    public RoomApiController(RoomService rooms) {
        this.rooms = rooms;
    }

    @GetMapping
    public List<RoomSummary> list() {
        return rooms.activeRooms();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomSummary create(@Valid @RequestBody CreateRoomRequest request,
                              @AuthenticationPrincipal UserDetails principal) {
        return rooms.summary(rooms.create(principal.getUsername(), request));
    }

    @PostMapping("/{code}/join")
    public RoomSummary join(@PathVariable String code, @AuthenticationPrincipal UserDetails principal) {
        return rooms.summary(rooms.join(principal.getUsername(), code));
    }

    @GetMapping("/{code}")
    public RoomState state(@PathVariable String code) {
        return rooms.require(code).snapshot(null);
    }
}
