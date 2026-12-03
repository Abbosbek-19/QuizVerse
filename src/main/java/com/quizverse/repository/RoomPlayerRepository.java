package com.quizverse.repository;

import com.quizverse.domain.RoomPlayer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoomPlayerRepository extends JpaRepository<RoomPlayer, Long> {

    Optional<RoomPlayer> findByRoomIdAndUserId(Long roomId, Long userId);
}
