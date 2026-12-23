# JGame — Architecture & Deployment Guide

**Version**: 3.1  
**Last Updated**: December 2026  
**Authors**: Silvere Martin-Michiellot, Google Gemini (Antigravity)

---

## Current Implementation Status

| Component | Status | Notes |
|---|---|---|
| Multi-Module Maven Build | ✅ Complete | 9 Maven modules targeting Java 25 |
| Core Engine (`jgame-core`) | ✅ Complete | Domain models, `GameState`/`GameAction`, `Gameplay`, `Tournament`, `MinimaxAI`/`RandomAI`, `PluginLoader`, `I18n`, `PasswordEncoderSingleton` |
| Server & Persistence (`jgame-server`) | ✅ Complete | Javalin 6 REST API, HikariCP + H2/PostgreSQL DAOs, JWT auth + `TokenBlacklist`, `RateLimiter`, `HtmlSanitizer`, `LobbyManager`, `ChatManager` |
| Desktop Client (`jgame-client-java`) | ✅ Complete | JavaFX 21 UI with REST client, automatic offline local-play fallback, and TestFX UI tests |
| Web Client (`jgame-client-web`) | ✅ Complete | Vanilla HTML/CSS/JS catalog, auth modals, 5-language i18n, playable Klondike Solitaire |
| Game Modules (`jgame-games/*`) | ✅ Complete | Chess, Checkers, Game of the Goose, Klondike Solitaire |
| Internationalization (i18n) | ✅ Complete | 5 locales: EN, FR, DE, ES, ZH |
| Docker & CI/CD | ✅ Complete | Multi-stage JDK 25 Dockerfile (non-root), `docker-compose.yml`, GitHub Actions CI |

---

## Module Structure

Persistence (`org.jgame.server.persistence`) was merged into `jgame-server` to simplify deployment and dependency management.

```text
JGame/
├── pom.xml                       # Parent POM (Java 25, dependency management, JaCoCo)
├── jgame-core/                   # Core API, models, AI, plugin loader, utilities, i18n
│   └── org.jgame.{ai, logic, model, parts, plugin, util, utils}
├── jgame-server/                 # REST API server + integrated persistence layer
│   └── org.jgame.server.{api, auth, chat, lobby, persistence, security}
├── jgame-client-java/            # JavaFX 21 desktop client
│   └── org.jgame.client (JGameApp, GameApiClient, GameConfigDialog)
├── jgame-client-web/             # Vanilla JavaScript / CSS web client
│   └── src/ (index.html, css/, js/, i18n/)
└── jgame-games/                  # Game plugins parent module
    ├── jgame-game-chess/         # ChessRules, ChessBoard, ChessMinimaxAI, ChessFXPanel, ChessPanel
    ├── jgame-game-checkers/      # CheckersRules, CheckersBoard, CheckersMinimaxAI, CheckersFXPanel, CheckersPanel
    ├── jgame-game-goose/         # GooseRules, GooseSquareTile, GooseFXPanel, GoosePanel
    └── jgame-game-solitaire/     # SolitaireRules, SolitaireSolver, SolitaireFXPanel
```

---

## Deployment Scenarios

### Scenario 1: Pure Core Library

```bash
mvn install -pl jgame-core
```

Use `org.jgame:jgame-core` as a standalone dependency for game abstractions, AI algorithms, and reusable parts (boards, cards, decks, dice, graphs).

### Scenario 2: Desktop Standalone / Offline Play

```bash
cd jgame-client-java
mvn javafx:run
```

If no server is reachable at `http://localhost:8080`, `JGameApp` automatically switches to **Offline Mode** so all 4 games remain playable locally (Human vs Human or Human vs AI).

### Scenario 3: Client-Server Network Mode

```bash
# 1. Start the REST API server (default port 8080)
cd jgame-server
mvn exec:java -Dexec.mainClass="org.jgame.server.JGameServer"

# 2. Start the JavaFX desktop client pointing to the server
cd jgame-client-java
mvn javafx:run -Dserver=http://localhost:8080
```

### Scenario 4: Web Client

`jgame-client-web` is pure Vanilla HTML/CSS/JavaScript with zero build step. Serve `jgame-client-web/src` over HTTP on port `3000`:

```bash
java -m jdk.httpserver -p 3000 -d jgame-client-web/src
```

Then open `http://localhost:3000`.

### Scenario 5: Docker Container

```bash
export JGAME_JWT_SECRET="replace-with-a-strong-random-secret-at-least-32-chars"
docker compose up --build
```

The multi-stage `Dockerfile` compiles with `maven:3.9-eclipse-temurin-25` and runs as a non-root `jgame` user on `eclipse-temurin:25-jre-alpine`.

---

## REST API Summary

| Endpoint | Method | Auth | Description |
|---|---|---|---|
| `/api/auth/register` | `POST` | Public *(rate-limited)* | Register user, returns JWT |
| `/api/auth/login` | `POST` | Public *(rate-limited)* | Authenticate user, returns JWT |
| `/api/auth/logout` | `POST` | Optional Bearer | Revoke JWT in `TokenBlacklist` |
| `/api/games` | `GET` | Public | List games (`?q=`, `?sort=name`) |
| `/api/games/{gameId}` | `GET` | Public | Game details |
| `/api/games/{gameId}/ratings` | `GET` | Public | Game ratings & average |
| `/api/user/profile` | `GET` / `PUT` | **JWT** | View or update user profile |
| `/api/user/scores` | `GET` | **JWT** | Current user game statistics |
| `/api/ratings/{gameId}` | `POST` / `PUT` / `DELETE` | **JWT** | Create, update, or delete rating |
| `/api/scores/{gameId}/leaderboard` | `GET` | **JWT** | Top scores (`?limit=10`, max 100) |
| `/health` | `GET` | Public | Health check (`OK`) |

See [API_GUIDE.md](API_GUIDE.md) for full details.

---

## Technology Stack

| Component | Technology | Version |
|---|---|---|
| Core Language | Java | 25 |
| Build Tool | Maven | 3.9+ |
| REST Framework | Javalin | 6.x |
| Authentication | JWT (JJWT) | 0.12.x |
| Password Hashing | jBCrypt | 0.4 (cost 12) |
| Desktop UI | JavaFX | 21.0.5 |
| Database | H2 (dev) / PostgreSQL (prod) | 2.2.224 / 42.7.4 |
| Connection Pool | HikariCP | 5.1.0 |
| JSON | Gson | 2.11.0 |
| Logging | Log4j 2 | 2.24.3 |
| Testing & Coverage | JUnit 5, Mockito, TestFX, JaCoCo | 5.11.3 / 5.14.2 / 4.0.18 / 0.8.14 |
