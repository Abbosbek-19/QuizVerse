package com.quizverse.game;

import com.quizverse.domain.Difficulty;
import com.quizverse.scoring.EasyScoringStrategy;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;

class RoomRegistryTest {

    @Test
    void codesUseOnlyUnambiguousCharacters() {
        RoomCodeGenerator generator = new RoomCodeGenerator();
        for (int i = 0; i < 500; i++) {
            assertThat(generator.next()).hasSize(6).matches("[" + RoomCodeGenerator.ALPHABET + "]+");
        }
    }

    @Test
    void nextUniqueSkipsTakenCodes() {
        RoomCodeGenerator generator = new RoomCodeGenerator();
        Set<String> taken = new HashSet<>();
        for (int i = 0; i < 200; i++) taken.add(generator.nextUnique(taken::contains));
        assertThat(taken).hasSize(200);
    }

    @Test
    void onlyOneRoomWinsARaceForTheSameCode() throws Exception {
        RoomRegistry registry = new RoomRegistry();
        ExecutorService pool = Executors.newFixedThreadPool(16);
        CountDownLatch go = new CountDownLatch(1);
        var futures = new java.util.ArrayList<Future<Boolean>>();
        for (int i = 0; i < 16; i++) {
            futures.add(pool.submit(() -> {
                go.await();
                return registry.register(new LiveRoom("SAME01", 1L, null, Difficulty.EASY, null, null, 10, 8,
                        new EasyScoringStrategy(), "host"));
            }));
        }
        go.countDown();
        int winners = 0;
        for (Future<Boolean> f : futures) if (f.get()) winners++;
        pool.shutdown();
        assertThat(winners).isEqualTo(1);
        assertThat(registry.size()).isEqualTo(1);
        assertThat(registry.find("same01")).isPresent(); // lookup is case-insensitive
    }
}
