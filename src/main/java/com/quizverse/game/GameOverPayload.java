package com.quizverse.game;

import java.util.List;

public record GameOverPayload(List<Standing> standings, List<String> winners, String reason) {
}
