# QuizVerse — Interactive Online Quiz Platform

> **Play. Challenge. Conquer.**
> A university *Application Programming in Java (APJ)* project: a real-time quiz platform built with
> Java 21, Spring Boot, PostgreSQL and WebSockets.

QuizVerse lets players

* play **Solo** quizzes (category, difficulty, 10/15/20 questions, server-timed countdown),
* battle **2–8 friends live** in **Multiplayer** rooms joined with a 6-character code,
* **create, edit and delete** their own quizzes,
* earn **achievements** and climb the **global leaderboard**.

| Requirement | Where it is demonstrated |
|---|---|
| **GUI** | Thymeleaf + custom Bootstrap 5 design system (`templates/`, `static/css/quizverse.css`) |
| **DBMS** | PostgreSQL, 10 normalized tables, Flyway migrations, JPA/Hibernate (`domain/`, `repository/`, `db/migration/`) |
| **Design patterns** | MVC, Repository, Strategy, Observer, Singleton (see [Design patterns](#design-patterns)) |
| **Networking** | REST API over HTTP + STOMP over WebSocket, multi-computer play (see [Networking](#networking)) |
| **Multithreading** | `ExecutorService`, `ScheduledExecutorService`, `CompletableFuture`, `ConcurrentHashMap`, `synchronized` (see [Multithreading](#multithreading)) |

---

## 1. Quick start

### Requirements
* **JDK 21 or newer** (`java -version`)
* **Docker Desktop** (for PostgreSQL), or a local PostgreSQL 14+ server
* No Maven installation needed: the project ships with the Maven Wrapper (`mvnw` / `mvnw.cmd`)

### Run

```bash
# 1. start PostgreSQL (database, user and password are all "quizverse")
docker compose up -d

# 2. start the application (first run downloads dependencies)
./mvnw spring-boot:run          # macOS / Linux / Git Bash
mvnw.cmd spring-boot:run        # Windows cmd / PowerShell

# 3. open the app
http://localhost:8080
```

Flyway creates the schema and loads sample data automatically on first start.

### Run everything in Docker (no JDK needed)

```bash
docker compose up -d --build     # builds the app image, starts PostgreSQL + the app
docker compose logs -f app       # follow the app log
docker compose down              # stop both (add -v to also delete the database)
```

If port 5432 is already used by a local PostgreSQL, create a `.env` file with `DB_HOST_PORT=5433`
(the app container talks to the database over the Docker network, so only the host port changes).

### Demo accounts

| Username | Password | Role |
|---|---|---|
| `alice`, `bob`, `charlie`, `diana`, `ethan` | `password123` | player |
| `admin` | `admin123` | administrator (can feature / edit / delete any quiz) |

### Using your own PostgreSQL

```sql
CREATE USER quizverse WITH PASSWORD 'quizverse';
CREATE DATABASE quizverse OWNER quizverse;
```

or point the app elsewhere with environment variables: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `PORT`.

### Playing from several computers

The server listens on all network interfaces. Find the host computer's LAN IP (`ipconfig` / `ip a`),
then classmates on the same network open `http://<host-ip>:8080`, register, and join the room code.
(Allow Java through the firewall on port 8080 if Windows asks.)

To try multiplayer alone, open a normal and a private/incognito browser window and log in as two different users.

---

## 2. Architecture

```
 Browser (HTML/CSS/JS, Bootstrap, STOMP.js)
     │  HTTP (pages, REST /api/**)            │  WebSocket /ws (STOMP)
     ▼                                         ▼
 ┌──────────────── Spring Boot (embedded Tomcat) ─────────────────────────┐
 │  web/          MVC controllers (Thymeleaf pages)                       │
 │  web/api/      REST controllers (JSON)                                 │
 │  ws/           STOMP @MessageMapping controller, disconnect listener   │
 │        │                                                               │
 │  service/      business logic, transactions, authorization checks      │
 │  game/         in-memory live game state + GameEngine (threads/timers) │
 │  scoring/      Strategy pattern: per-difficulty scoring                │
 │  event/        Observer pattern: GameEventPublisher + listeners        │
 │        │                                                               │
 │  repository/   Spring Data JPA repositories                            │
 │  domain/       JPA entities                                            │
 └────────┬───────────────────────────────────────────────────────────────┘
          ▼
     PostgreSQL (schema + seed via Flyway)
```

Running multiplayer rooms live **in memory** (fast, real-time); everything that must survive —
rooms, participants, sessions, results, achievements — is written to PostgreSQL.

### Folder structure

```
QuizVerse/
├── pom.xml                         Maven build (Spring Boot 3.5, Java 21)
├── mvnw, mvnw.cmd, .mvn/           Maven Wrapper
├── docker-compose.yml              PostgreSQL 16
├── scripts/
│   └── multiplayer-smoke-test.mjs  headless 3-player WebSocket test (Node 22)
└── src/
    ├── main/java/com/quizverse/
    │   ├── QuizVerseApplication.java
    │   ├── config/        SecurityConfig, WebSocketConfig, ConcurrencyConfig, GameSettings, AppConfig
    │   ├── domain/        User, Quiz, Question, AnswerOption, GameRoom, RoomPlayer,
    │   │                  GameSession, GameResult, Achievement, UserAchievement (+ enums)
    │   ├── repository/    one Spring Data repository per aggregate
    │   ├── dto/           forms (validated) and read-only projections/records
    │   ├── scoring/       ScoringStrategy + Easy/Medium/Hard strategies + factory
    │   ├── event/         GameEvent, GameEventPublisher, listeners (broadcast, achievements, notifications)
    │   ├── game/          SoloGame, LiveRoom, LivePlayer, GameEngine, RoomRegistry, RoomCodeGenerator, views
    │   ├── service/       Quiz/User/SoloGame/Room/Achievement/Leaderboard/Dashboard services,
    │   │                  GameRecordService (persistence), MaintenanceTasks (@Scheduled)
    │   ├── security/      UserDetailsService
    │   ├── web/           MVC controllers, model advice, error handling
    │   │   └── api/       REST controllers
    │   └── ws/            STOMP controller, session tracker, disconnect listener
    ├── main/resources/
    │   ├── application.properties
    │   ├── db/migration/  V1__schema.sql, V2__seed_data.sql, V3__football_and_history_quizzes.sql, V4__harder_football_quizzes.sql, V5__modern_football_quizzes.sql
    │   ├── templates/     Thymeleaf pages (+ fragments/layout.html)
    │   └── static/        css/quizverse.css, js/app.js, js/solo-play.js, js/room.js, js/quiz-form.js
    └── test/java/com/quizverse/   JUnit 5 + Mockito tests
```

---

## 3. Database design

Ten normalized tables (3NF). Statistics such as total points or win counts are **not stored redundantly**
— they are aggregated from `game_results` with SQL.

```mermaid
erDiagram
    USERS ||--o{ QUIZZES : authors
    QUIZZES ||--o{ QUESTIONS : contains
    QUESTIONS ||--|{ ANSWER_OPTIONS : "has 4"
    USERS ||--o{ GAME_ROOMS : hosts
    QUIZZES |o--o{ GAME_ROOMS : "optionally played in"
    GAME_ROOMS ||--o{ ROOM_PLAYERS : has
    USERS ||--o{ ROOM_PLAYERS : joins
    GAME_ROOMS |o--o{ GAME_SESSIONS : produces
    QUIZZES |o--o{ GAME_SESSIONS : "played as"
    GAME_SESSIONS ||--|{ GAME_RESULTS : records
    USERS ||--o{ GAME_RESULTS : achieves
    ACHIEVEMENTS ||--o{ USER_ACHIEVEMENTS : "awarded as"
    USERS ||--o{ USER_ACHIEVEMENTS : earns
```

| Table | Purpose | Key constraints |
|---|---|---|
| `users` | accounts (BCrypt hash, role USER/ADMIN) | unique username, unique email, role check |
| `quizzes` | quiz metadata | FK author → users (cascade), difficulty check, index on (category, difficulty) |
| `questions` | quiz questions, ordered | FK quiz (cascade) |
| `answer_options` | exactly 4 options per question | unique (question, position), position 0–3, **partial unique index: max one correct option** |
| `game_rooms` | multiplayer rooms | unique code, 2–8 players check, status check |
| `room_players` | room membership | unique (room, user) |
| `game_sessions` | one completed game (solo or multiplayer) | mode check, FK room/quiz `ON DELETE SET NULL` |
| `game_results` | per-player outcome of a session | unique (session, user), score ≥ 0, correct ≤ total |
| `achievements` | achievement catalogue | unique code |
| `user_achievements` | earned achievements | unique (user, achievement) |

All tables have surrogate `BIGINT` identity keys and `created_at`-style timestamps.
Hibernate runs with `ddl-auto=validate`, so the JPA mapping is checked against the migration on every start.

**Sample data** (`V2`–`V5` migrations): 6 users, 23 quizzes (every category × difficulty covered),
185 questions, 11 achievements, and a short game history so leaderboards and activity feeds are populated.

---

## 4. Design patterns

| Pattern | Where | Why it is needed |
|---|---|---|
| **MVC** | `web/*Controller` → `templates/*.html`, models from services | Separates HTTP handling, business logic and presentation. |
| **Repository** | `repository/*Repository` (Spring Data JPA) | Services never write SQL directly; aggregate queries (leaderboard, stats) live in one place. |
| **Strategy** | `scoring/ScoringStrategy` with `Easy/Medium/HardScoringStrategy`, chosen by `ScoringStrategyFactory` | Each difficulty has its own timer and formula (speed bonus, streak multiplier). Solo and multiplayer code just call `strategy.score(...)` — adding a difficulty means adding a class. |
| **Observer** | `event/GameEventPublisher` (subject) and `GameEventListener`s: `RoomBroadcastListener`, `AchievementListener`, `NotificationListener` | The game engine only *publishes* events (player joined, question started, game finished...). Observers independently broadcast to WebSocket clients, evaluate achievements in the background and push "achievement unlocked" toasts. A failing observer cannot break the game. |
| **Singleton** | Spring-managed singleton beans: `RoomRegistry`, `GameEngine`, thread pools in `ConcurrencyConfig` | Exactly one registry of live rooms and one set of thread pools must exist for the whole server; Spring guarantees this without hand-written `getInstance()` code. |

---

## 5. Networking

### REST API (JSON, session-authenticated, CSRF-protected)

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/solo/start` | start a solo game `{category, difficulty, questionCount}` or `{quizId}` |
| `GET` | `/api/solo/{gameId}/question` | current question — **never contains the correct answer** |
| `POST` | `/api/solo/{gameId}/answer` | `{optionId}` (or `null` on timeout) → correctness, points, total |
| `GET` | `/api/rooms` | live rooms |
| `POST` | `/api/rooms` | create a room |
| `POST` | `/api/rooms/{code}/join` | join a room |
| `GET` | `/api/rooms/{code}` | room state |
| `GET` | `/api/quizzes?category=&difficulty=&q=&page=` | browse public quizzes |
| `GET` | `/api/categories` | category statistics |
| `GET` | `/api/leaderboard?limit=` | global ranking |
| `GET` | `/api/me/stats`, `/api/me/achievements` | current player's stats / achievements |

Unauthenticated API calls get `401`; rule violations return `{"error": "..."}` with `403/404/409`.

### WebSocket protocol (STOMP over `ws://host:8080/ws`)

The WebSocket handshake is authenticated with the normal login session, so a player can only act as themselves.

| Direction | Destination | Payload |
|---|---|---|
| client → server | `/app/room/{code}/connect` | – (server replies with full `RoomState` on `/user/queue/room-state`) |
| client → server | `/app/room/{code}/start` | – (host only) |
| client → server | `/app/room/{code}/answer` | `{"optionId": 123}` |
| client → server | `/app/room/{code}/leave` | – |
| server → room | `/topic/room/{code}` | `{type, payload}` where type ∈ `PLAYER_JOINED, PLAYER_LEFT, HOST_CHANGED, GAME_STARTING, QUESTION_STARTED, PLAYER_ANSWERED, QUESTION_ENDED, GAME_OVER, ROOM_CLOSED` |
| server → player | `/user/queue/errors`, `/user/queue/notifications` | errors, achievement toasts |

**Synchronisation:** questions are pushed to all players at the same moment; timers are sent as *remaining
milliseconds* so computers with different clocks still count down correctly. The correct option is revealed only
in `QUESTION_ENDED`.

**Disconnections:** a lost connection in the lobby has an 8-second grace period (page reloads); in a running game
the player keeps their score, the host role moves to another player, the round ends early once all *connected*
players have answered, and if everybody leaves the game is finished and saved.

---

## 6. Multithreading

| Mechanism | Where | Purpose |
|---|---|---|
| `ExecutorService` (fixed pool `qv-worker-*`) | `ConcurrencyConfig`, used by `GameEngine`, `AchievementListener`, `DashboardService` | background work: saving multiplayer results, evaluating achievements, DB updates — never blocks the game loop or HTTP threads |
| `ScheduledExecutorService` (`qv-timer-*`) | `GameEngine` | lobby countdown, per-question timers, review pauses, reconnect grace periods |
| `CompletableFuture` | `DashboardService.load` | five independent dashboard queries run in parallel |
| `@Scheduled` | `MaintenanceTasks` | every minute: close idle rooms, drop abandoned solo games |
| `ConcurrentHashMap` | `RoomRegistry`, `SoloGameService`, `RoomSessionTracker`, per-user locks | thread-safe maps accessed from many request/WebSocket threads |
| `CopyOnWriteArrayList` | `GameEventPublisher` | listeners read by many threads, rarely modified |
| `synchronized` | per `LiveRoom` and per `SoloGame`; per-user lock in `AchievementListener` | all events for one room are applied one at a time (answers, timers, disconnects) while different rooms run in parallel; a double-click cannot answer twice; one achievement is never awarded twice |

Stale timers are handled safely: each scheduled "end question" task carries the question index it was created for,
so if everybody answered early and the question already moved on, the old timer does nothing.

---

## 7. Security & validation

* BCrypt password hashing, session-based form login, logout, CSRF protection for forms **and** REST calls.
* Bean Validation on every form (`RegisterForm`, `QuizForm` incl. nested questions, `ProfileForm`).
* Role-based access: only `ADMIN` can feature quizzes (`@PreAuthorize`); only the author or an admin can edit/delete a quiz (checked in `QuizService`).
* Private quizzes are hidden from other users; quiz detail pages never show answers to players.
* All answers are validated and scored **on the server**; the server measures the response time itself.

---

## 8. Testing

### Automated tests (JUnit 5 + Mockito)

```bash
./mvnw test
```

37 tests, no database required:

| Test class | Covers |
|---|---|
| `ScoringStrategyTest` | each strategy's formula, streak caps, factory |
| `SoloGameTest` | timing, timeout, invalid options, finishing, **concurrent duplicate answers** |
| `GameEngineTest` | host-only start, full game with real thread pools, early question end, disconnect handling, host transfer, ties |
| `RoomRegistryTest` | room codes, **16 threads racing for one code** |
| `GameEventPublisherTest` | observer delivery and isolation of failing listeners |
| `SoloGameServiceTest` | persistence + event on finish, ownership checks, cleanup (Mockito) |
| `AchievementServiceTest` | awarding rules (Mockito) |
| `QuizServiceTest` | authorization: stranger vs author vs admin (Mockito) |

### Multiplayer end-to-end test

With the app running:

```bash
node scripts/multiplayer-smoke-test.mjs
```

Logs in `alice`, `bob` and `charlie`, creates and joins a room over REST, connects three STOMP clients, plays a full
5-question game (charlie "closes the tab" mid-game) and prints the live event stream, final standings and leaderboard.

### Manual test checklist

1. Register a new account → log in → dashboard shows zero stats.
2. Solo: pick a category/difficulty/count → answer, let one question time out → result page → dashboard/profile updated.
3. Create a quiz with 2+ questions → play it from its page → edit it → delete it. Try opening another user's edit URL (→ 403).
4. Multiplayer: window A creates a room, window B (incognito, other user) joins with the code → A starts → both answer → live leaderboard, winner → close B mid-game to see disconnect handling.
5. Leaderboard and profile achievements reflect the games played.

---

## 9. Team division (suggested)

| Student 1 — Frontend & Solo | Student 2 — Backend & Multiplayer |
|---|---|
| Design system (`quizverse.css`), layout fragments, dashboard | Entities, Flyway migrations, repositories |
| Auth pages, profile pages | REST API, Spring Security config |
| Solo mode UI (`solo/*.html`, `solo-play.js`) | `GameEngine`, WebSocket/STOMP, `room.js` protocol |
| Quiz editor (`quizzes/*.html`, `quiz-form.js`) | Scoring strategies, leaderboard & achievements |

**Together:** integration, tests, design patterns, networking & multithreading explanation, final presentation.

---

## 10. Tech stack

Java 21 · Spring Boot 3.5 (Web MVC, Data JPA, Security, WebSocket, Validation) · Hibernate 6 · PostgreSQL 16 ·
Flyway · Thymeleaf · Bootstrap 5.3 + Bootstrap Icons · STOMP.js · JUnit 5 · Mockito · Maven.
