package com.quizverse.web;

import com.quizverse.service.GameException;
import com.quizverse.service.NotFoundException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Renders friendly error pages for HTML controllers. */
@ControllerAdvice(annotations = Controller.class)
@Order(Ordered.LOWEST_PRECEDENCE)
public class WebExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(NotFoundException ex, Model model) {
        return error(model, 404, "Not found", ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String forbidden(AccessDeniedException ex, Model model) {
        return error(model, 403, "Access denied", ex.getMessage());
    }

    @ExceptionHandler(GameException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String gameRule(GameException ex, Model model) {
        return error(model, 409, "Can't do that", ex.getMessage());
    }

    private String error(Model model, int status, String title, String message) {
        model.addAttribute("status", status);
        model.addAttribute("error", title);
        model.addAttribute("message", message);
        return "error";
    }
}
