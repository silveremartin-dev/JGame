# JGame Platform

A modern, modular **Java 25** game platform supporting turn-based board and card games with a clean client-server architecture, JavaFX desktop UI, Vanilla JS web client, pluggable AI opponents, and enterprise-grade security.

[![JGame CI](https://github.com/silvere-martin/JGame/actions/workflows/maven.yml/badge.svg)](https://github.com/silvere-martin/JGame/actions/workflows/maven.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![Java 25](https://img.shields.io/badge/Java-25-orange.svg)](https://openjdk.org/projects/jdk/25/)
[![JavaFX 21](https://img.shields.io/badge/JavaFX-21-blue.svg)](https://openjfx.io/)

---

## Screenshots

| Chess (JavaFX) | Checkers (JavaFX) |
| :---: | :---: |
| ![Chess in action](docs/images/chess-javafx.png) | ![Checkers in action](docs/images/checkers-javafx.png) |

| Game of the Goose (JavaFX) | Klondike Solitaire (JavaFX) |
| :---: | :---: |
| ![Game of the Goose in action](docs/images/goose-javafx.png) | ![Solitaire in action](docs/images/solitaire-javafx.png) |

---

## Architecture

JGame is organized as a **9-module Maven project** targeting **Java 25** (persistence is integrated directly into `jgame-server`):

```text
JGame/
├── pom.xml                       # Parent POM (Java 25, dependency & plugin management, JaCoCo)
├── jgame-core/                   # Domain models, game abstractions, AI (Minimax/Random), plugin loader, BCrypt, i18n
├── jgame-server/                 # Javalin 6 REST API, HikariCP + H2/PostgreSQL DAOs, JWT auth, rate limiting, lobby & chat managers
├── jgame-client-java/            # JavaFX 21 desktop client with REST API integration, offline fallback & TestFX UI tests
├── jgame-client-web/             # Vanilla JavaScript / CSS responsive web client (with playable Klondike Solitaire)
├── jgame-games/                  # Parent module for game engine plugins
│   ├── jgame-game-chess/         # Chess engine (castling, en passant, promotion, checkmate/stalemate), Minimax AI, JavaFX & Swing panels
│   ├── jgame-game-checkers/      # Checkers engine (mandatory captures, multi-jump chains, king promotion), Minimax AI, JavaFX & Swing panels
│   ├── jgame-game-goose/         # Game of the Goose (63-square board, special tiles, bounce-back, 2–6 players), JavaFX & Swing panels
│   └── jgame-game-solitaire/     # Klondike Solitaire (7 tableaus, stock recycling, foundations, auto-complete, solver), JavaFX panel
├── launchers/                    # Standalone .bat / .sh launchers for each game
└── docs/                         # Architecture, REST API, Testing, Contributing, Credits & per-game documentation
```

---

## Features

- **4 Classic Games Included**:
  - **Chess** — Full rule validation (castling, en passant, pawn promotion, check/checkmate/stalemate) with Minimax Alpha-Beta AI and Random AI.
  - **Checkers** — Mandatory capture enforcement, multi-jump chains, king promotion, and Minimax / Random AI.
  - **Game of the Goose** — 2 to 6 players on the 63-square track with Bridge, Inn, Well, Labyrinth, Prison, Death, and Goose bounce-back rules.
  - **Klondike Solitaire** — Single-player card game with stock/waste recycling, drag-and-drop and click-to-move, scoring, timer, hints, and auto-complete.
- **Security Hardening**:
  - **BCrypt Password Hashing** (cost factor 12, 72-byte UTF-8 boundary enforced) with constant-time legacy upgrade support.
  - **JWT Authentication** (HMAC-SHA256 via JJWT 0.12) with ephemeral random dev key generation (no hardcoded secret), O(1) `TokenBlacklist` revocation on logout, and user-wide token invalidation on password change.
  - **Rate Limiting** on authentication endpoints (`HTTP 429 Too Many Requests`) with bounded memory eviction.
  - **Input Validation & XSS Protection** via `InputValidator`, `HtmlSanitizer`, and client-side HTML escaping.
  - **Zip-Slip & Zip-Bomb Protection** + asset path containment in `PluginLoader`.
  - **Configurable CORS** via `JGAME_CORS_ORIGINS` (defaults to `http://localhost:3000,http://localhost:8080`).
- **Cross-Platform Clients**:
  - **JavaFX 21 Desktop Client** (`jgame-client-java`) with online REST API mode and automatic offline local-play fallback.
  - **Vanilla JS Web Client** (`jgame-client-web`) with multi-language UI, search/sort catalog, auth modals, and playable Solitaire.
- **Internationalization (i18n)**: 5 locales supported across core and web client — English (`en`), French (`fr`), German (`de`), Spanish (`es`), and Chinese (`zh`).
- **Automated Testing & Coverage**: JUnit 5, Mockito, TestFX (Monocle headless support), and JaCoCo coverage reports.

---

## Requirements

- **Java**: JDK 25 or higher
- **Maven**: 3.9+
- **Database**: H2 (embedded, default) or PostgreSQL 16+
- **Docker** *(optional)*: For containerized server deployment

---

## Building & Testing

Run the full automated test suite across all 9 Maven modules:

```bash
mvn clean test
```

Build and package all modules:

```bash
mvn clean install
```

Skip tests for a fast package build:

```bash
mvn clean install -DskipTests
```

Generate JaCoCo test coverage reports (`<module>/target/site/jacoco/index.html`):

```bash
mvn test jacoco:report
```

---

## Running the Application

### 1. Start the REST API Server

```bash
cd jgame-server
mvn exec:java -Dexec.mainClass="org.jgame.server.JGameServer"
```

The server listens on port `8080` by default (override with `--port <port>`).

#### Key Environment Variables

| Variable | Description | Default |
|---|---|---|
| `JGAME_JWT_SECRET` | HMAC-SHA256 signing secret (min 32 bytes) | Ephemeral random 256-bit key (dev only) |
| `JGAME_DB_URL` | JDBC database URL (H2 or PostgreSQL) | `jdbc:h2:./data/jgame;AUTO_SERVER=TRUE` |
| `JGAME_DB_USER` | Database username | `sa` |
| `JGAME_DB_PASSWORD` | Database password | *(empty)* |
| `JGAME_CORS_ORIGINS` | Comma-separated allowed CORS origins | `http://localhost:3000,http://localhost:8080` |

### 2. Start the JavaFX Desktop Client

```bash
cd jgame-client-java
mvn javafx:run
```

To connect to a custom server URL:

```bash
mvn javafx:run -Dserver=http://localhost:8080
```

You can also launch individual games directly via the scripts in [`launchers/`](launchers/README.md) (e.g., `launchers/chess.bat` or `./launchers/chess.sh`).

### 3. Open the Web Client

Serve `jgame-client-web/src/` over HTTP (port `3000` matches the default server CORS allowlist), for example using the JDK built-in web server:

```bash
java -m jdk.httpserver -p 3000 -d jgame-client-web/src
```

Then open [http://localhost:3000](http://localhost:3000) in your browser.

### 4. Run with Docker

```bash
export JGAME_JWT_SECRET="replace-with-a-strong-random-secret-at-least-32-chars"
docker compose up --build
```

---

## REST API Reference

| Endpoint | Method | Auth Required | Description |
|---|---|---|---|
| `/api/auth/register` | `POST` | No *(rate-limited)* | Register a new user account and receive a JWT |
| `/api/auth/login` | `POST` | No *(rate-limited)* | Authenticate user and obtain a JWT |
| `/api/auth/logout` | `POST` | Optional Bearer | Revoke the active JWT in `TokenBlacklist` |
| `/api/games` | `GET` | No | List available games (`?q=`, `?sort=name`) |
| `/api/games/{gameId}` | `GET` | No | Get game descriptor and metadata |
| `/api/games/{gameId}/ratings` | `GET` | No | Get ratings, average score, and count for a game |
| `/api/user/profile` | `GET` | **Yes (JWT)** | Retrieve current user profile |
| `/api/user/profile` | `PUT` | **Yes (JWT)** | Update email and/or password (revokes prior tokens on password change) |
| `/api/user/scores` | `GET` | **Yes (JWT)** | Get game statistics for the current user |
| `/api/ratings/{gameId}` | `POST` | **Yes (JWT)** | Create/upsert a game rating (1–5 stars + sanitized comment) |
| `/api/ratings/{gameId}` | `PUT` | **Yes (JWT)** | Update an existing rating |
| `/api/ratings/{gameId}` | `DELETE` | **Yes (JWT)** | Delete a user's rating (`204 No Content`) |
| `/api/scores/{gameId}/leaderboard` | `GET` | **Yes (JWT)** | Retrieve top scores for a game (`?limit=10`, clamped 1–100) |
| `/health` | `GET` | No | Plain-text health check (`OK`) |

For full request/response payloads and client examples, see [docs/API_GUIDE.md](docs/API_GUIDE.md).

---

## Documentation

- [Architecture & Deployment Guide](docs/ARCHITECTURE.md)
- [REST API Reference Guide](docs/API_GUIDE.md)
- [Testing & Quality Assurance Guide](docs/TESTING_GUIDE.md)
- [Test Plan & Coverage Matrix](docs/TEST_PLAN.md)
- [Contributing Guidelines](docs/CONTRIBUTING.md)
- [Credits & Third-Party Licenses](docs/CREDITS.md)
- **Game Rules & Engine Docs**:
  - [Chess](docs/games/CHESS.md)
  - [Checkers](docs/games/CHECKERS.md)
  - [Game of the Goose](docs/games/GOOSE.md)
  - [Klondike Solitaire](docs/games/SOLITAIRE.md)
- [Standalone Game Launchers](launchers/README.md)

Generate aggregate Javadoc across all modules:

```bash
mvn javadoc:aggregate
```

---

## License

Distributed under the MIT License. See [LICENSE](LICENSE) for details.

## Authors & Contributors

- **Silvere Martin-Michiellot** — Original Author (<silvere.martin@gmail.com>)
- **Google Gemini (Antigravity)** — Multi-module architecture, security hardening, full test suite, REST API, JavaFX & Web clients
