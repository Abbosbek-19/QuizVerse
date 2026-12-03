package com.quizverse.security;

import com.quizverse.domain.User;
import com.quizverse.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Loads users for Spring Security. Users may sign in with their username or e-mail address. */
@Service
public class QuizVerseUserDetailsService implements UserDetailsService {

    private final UserRepository users;

    public QuizVerseUserDetailsService(UserRepository users) {
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String login) throws UsernameNotFoundException {
        String value = login == null ? "" : login.trim();
        User user = users.findByUsernameIgnoreCase(value)
                .or(() -> users.findByEmailIgnoreCase(value))
                .orElseThrow(() -> new UsernameNotFoundException("Unknown user " + value));
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPasswordHash())
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())))
                .build();
    }
}
