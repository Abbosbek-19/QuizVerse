package com.quizverse.web;

import com.quizverse.domain.Category;
import com.quizverse.domain.Difficulty;
import com.quizverse.dto.CreateRoomRequest;
import com.quizverse.service.GameException;
import com.quizverse.service.NotFoundException;
import com.quizverse.service.QuizService;
import com.quizverse.service.RoomService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/multiplayer")
public class MultiplayerController {

    private final RoomService rooms;
    private final QuizService quizzes;

    public MultiplayerController(RoomService rooms, QuizService quizzes) {
        this.rooms = rooms;
        this.quizzes = quizzes;
    }

    @GetMapping
    public String lobby(@RequestParam(required = false) Long quizId, Model model) {
        model.addAttribute("rooms", rooms.activeRooms());
        model.addAttribute("quizzes", quizzes.playableQuizzes());
        model.addAttribute("selectedQuizId", quizId);
        return "multiplayer/lobby";
    }

    @PostMapping("/create")
    public String create(@RequestParam(required = false) String category,
                         @RequestParam(defaultValue = "MEDIUM") Difficulty difficulty,
                         @RequestParam(defaultValue = "10") int questionCount,
                         @RequestParam(defaultValue = "8") int maxPlayers,
                         @RequestParam(required = false) Long quizId,
                         @AuthenticationPrincipal UserDetails principal, RedirectAttributes redirect) {
        Category cat = category == null || category.isBlank() || "MIXED".equals(category)
                ? null : Category.valueOf(category);
        try {
            var room = rooms.create(principal.getUsername(),
                    new CreateRoomRequest(cat, difficulty, questionCount, maxPlayers, quizId));
            return "redirect:/multiplayer/room/" + room.getCode();
        } catch (GameException | NotFoundException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/multiplayer";
        }
    }

    @PostMapping("/join")
    public String join(@RequestParam String code, RedirectAttributes redirect) {
        String normalized = code == null ? "" : code.trim().toUpperCase();
        if (!normalized.matches("[A-Z0-9]{4,8}")) {
            redirect.addFlashAttribute("error", "Enter a valid room code");
            return "redirect:/multiplayer";
        }
        return "redirect:/multiplayer/room/" + normalized;
    }

    @GetMapping("/room/{code}")
    public String room(@PathVariable String code, @AuthenticationPrincipal UserDetails principal,
                       Model model, RedirectAttributes redirect) {
        try {
            var room = rooms.join(principal.getUsername(), code);
            model.addAttribute("room", rooms.summary(room));
            return "multiplayer/room";
        } catch (GameException | NotFoundException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/multiplayer";
        }
    }
}
