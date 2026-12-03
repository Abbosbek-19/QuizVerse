package com.quizverse.repository;

import com.quizverse.domain.GameRoom;
import com.quizverse.domain.RoomStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;

public interface GameRoomRepository extends JpaRepository<GameRoom, Long> {

    Optional<GameRoom> findByCode(String code);

    boolean existsByCode(String code);

    @Modifying
    @Query("update GameRoom r set r.status = :newStatus where r.status in :statuses")
    int updateStatuses(@Param("statuses") Collection<RoomStatus> statuses, @Param("newStatus") RoomStatus newStatus);
}
