package com.quizverse.service;

import com.quizverse.config.GameSettings;
import com.quizverse.game.GameEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Scheduled housekeeping: idle rooms, abandoned solo games, stale rooms after a restart. */
@Component
public class MaintenanceTasks {

    private static final Logger log = LoggerFactory.getLogger(MaintenanceTasks.class);

    private final GameEngine engine;
    private final SoloGameService soloGames;
    private final GameRecordService records;
    private final GameSettings settings;

    public MaintenanceTasks(GameEngine engine, SoloGameService soloGames, GameRecordService records,
                            GameSettings settings) {
        this.engine = engine;
        this.soloGames = soloGames;
        this.records = records;
        this.settings = settings;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void closeRoomsFromPreviousRun() {
        int closed = records.closeOrphanedRooms();
        if (closed > 0) log.info("Closed {} rooms left over from a previous run", closed);
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void cleanUp() {
        int rooms = engine.cleanup(System.currentTimeMillis());
        int solo = soloGames.removeIdleGames(settings.soloIdleMinutes() * 60_000L);
        if (rooms + solo > 0) log.info("Cleanup removed {} rooms and {} idle solo games", rooms, solo);
    }
}
