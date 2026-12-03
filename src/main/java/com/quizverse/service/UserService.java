package com.quizverse.service;

import com.quizverse.domain.User;
import com.quizverse.dto.ProfileForm;
import com.quizverse.dto.RegisterForm;
import com.quizverse.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class UserService {

    public static final List<String> AVATAR_COLORS = List.of(
            "#8b5cf6", "#a855f7", "#6366f1", "#ec4899", "#22d3ee", "#10b981", "#f59e0b", "#ef4444");

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    /** Thrown with a field name so the controller can attach the error to the right input. */
    public static class RegistrationException extends RuntimeException {
        private final String field;

        public RegistrationException(String field, String message) {
            super(message);
            this.field = field;
        }

        public String getField() { return field; }
    }

    @Transactional
    public User register(RegisterForm form) {
        if (!form.getPassword().equals(form.getConfirmPassword())) {
            throw new RegistrationException("confirmPassword", "Passwords do not match");
        }
        if (users.existsByUsernameIgnoreCase(form.getUsername())) {
            throw new RegistrationException("username", "This username is already taken");
        }
        if (users.existsByEmailIgnoreCase(form.getEmail())) {
            throw new RegistrationException("email", "An account with this email already exists");
        }
        User user = new User(form.getUsername(), form.getEmail().toLowerCase(),
                passwordEncoder.encode(form.getPassword()), form.getDisplayName());
        user.setAvatarColor(AVATAR_COLORS.get(ThreadLocalRandom.current().nextInt(AVATAR_COLORS.size())));
        return users.save(user);
    }

    @Transactional(readOnly = true)
    public User require(String username) {
        return users.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new NotFoundException("User " + username + " not found"));
    }

    @Transactional(readOnly = true)
    public Optional<User> find(String username) {
        return users.findByUsernameIgnoreCase(username);
    }

    public ProfileForm profileForm(User user) {
        ProfileForm form = new ProfileForm();
        form.setDisplayName(user.getDisplayName());
        form.setEmail(user.getEmail());
        form.setBio(user.getBio());
        form.setAvatarColor(user.getAvatarColor());
        return form;
    }

    @Transactional
    public User updateProfile(String username, ProfileForm form) {
        User user = require(username);
        users.findByEmailIgnoreCase(form.getEmail())
                .filter(other -> !other.getId().equals(user.getId()))
                .ifPresent(other -> {
                    throw new RegistrationException("email", "This email is used by another account");
                });
        user.setDisplayName(form.getDisplayName());
        user.setEmail(form.getEmail().toLowerCase());
        user.setBio(form.getBio() == null || form.getBio().isBlank() ? null : form.getBio().trim());
        if (form.getAvatarColor() != null) user.setAvatarColor(form.getAvatarColor());
        return users.save(user);
    }
}
