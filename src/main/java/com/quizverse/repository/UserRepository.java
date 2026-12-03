package com.quizverse.repository;

import com.quizverse.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Repository pattern: Spring Data generates the implementation at runtime. */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsernameIgnoreCase(String username);

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);
}
