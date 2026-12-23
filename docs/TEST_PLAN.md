# JGame Test Plan & Coverage Matrix

**Last Updated**: December 2026

---

## Quality Targets

- **Zero Failures / Zero Regressions**: All 9 Maven modules must pass `mvn clean test`.
- **Tools**: JUnit 5, Mockito 5, TestFX 4 + Monocle, JaCoCo 0.8.14.

---

## Module Test Status

### 1. `jgame-core`
- [x] Domain models (`GameRating`, `GameScore`, `GameState`, `GameAction`)
- [x] AI engines (`MinimaxAI` alpha-beta + perspective handling, `RandomAI`)
- [x] Utilities (`I18n` 5-locale lookup, `ImageLoader`, `PasswordEncoderSingleton` BCrypt 72-byte limit)
- [x] Core integration & tournament tests (`CoreIntegrationTest`, `TournamentTest`)

### 2. `jgame-server`
- [x] Security suite (`JwtAuthHandler`, `TokenBlacklist`, `RateLimiter`, `HtmlSanitizer`, `InputValidator`)
- [x] Concurrency & lobbies (`GameLobby`, `LobbyManager`, `ChatManager`)
- [x] Persistence DAOs (`UserDAO`, `RatingDAO`, `UserGameStatsDAO`, `ScoreDAO`, `DatabaseManager`)

### 3. `jgame-games`
- [x] **Chess**: `ChessRulesTest` & `ChessUITest` (piece movement, castling, en passant, promotion, check/checkmate, Minimax AI, UI)
- [x] **Checkers**: `CheckersRulesTest` & `CheckersUITest` (mandatory captures, multi-jump chains, king promotion, UI reset/animation safety)
- [x] **Game of the Goose**: `GooseRulesTest` & `GooseUITest` (63-square track, special squares, bounce-back, deadlock prevention, UI)
- [x] **Solitaire**: `SolitaireUITest` (stock/waste recycling, tableau/foundation rules, scoring, auto-complete, UI)

### 4. `jgame-client-java`
- [x] `ClientDiscoveryTest` (all 4 games launch cleanly)
- [x] `ClientUITest` (JavaFX startup and offline local-play fallback)

---

## Generating Coverage Reports

```bash
mvn clean test
```

Inspect HTML coverage reports in:
- `jgame-core/target/site/jacoco/index.html`
- `jgame-server/target/site/jacoco/index.html`
- `jgame-client-java/target/site/jacoco/index.html`
- `jgame-games/*/target/site/jacoco/index.html`
