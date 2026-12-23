# JGame Testing Guide

**Version**: 2.0  
**Last Updated**: December 2026

---

## Overview

JGame uses **JUnit 5** and **Mockito** for unit and integration tests, **TestFX** (with Monocle headless support) for JavaFX UI tests, and **JaCoCo** for code coverage reporting across all 9 Maven modules.

---

## Running Tests

### All Modules

```bash
mvn clean test
```

### Headless UI Tests (CI / No Display)

```bash
mvn test -Dtestfx.headless=true -Dheadless=true
```

### Specific Module

```bash
mvn test -pl jgame-core
mvn test -pl jgame-server
mvn test -pl jgame-client-java
mvn test -pl jgame-games/jgame-game-chess
mvn test -pl jgame-games/jgame-game-checkers
mvn test -pl jgame-games/jgame-game-goose
mvn test -pl jgame-games/jgame-game-solitaire
```

### Single Test Class or Method

```bash
mvn test -Dtest=ChessRulesTest
mvn test -Dtest=CheckersUITest#testGameReset
```

---

## Code Coverage (JaCoCo)

JaCoCo runs automatically during `mvn test` and generates HTML reports for every module:

```bash
mvn clean test
```

Open `<module>/target/site/jacoco/index.html` to inspect line and branch coverage.

---

## Test Categories

### 1. Core Logic & AI Tests (`jgame-core`)
- `MinimaxAITest`, `RandomAITest`
- `GameStateTest`, `GameActionTest`, `TournamentTest`, `GameplayTest`
- `GameRatingTest`, `GameScoreTest`
- `I18nTest`, `ImageLoaderTest`, `PasswordEncoderSingletonTest`

### 2. Server & Security Tests (`jgame-server`)
- `JwtAuthHandlerTest`, `TokenBlacklistTest`, `RateLimiterTest`
- `HtmlSanitizerTest`, `InputValidatorTest`
- `GameLobbyTest`, `LobbyManagerTest`, `ChatManagerTest`
- DAO & controller tests against embedded H2

### 3. Game Engine & UI Tests (`jgame-games/*`)
- **Chess**: `ChessRulesTest`, `ChessUITest`
- **Checkers**: `CheckersRulesTest`, `CheckersUITest`
- **Goose**: `GooseRulesTest`, `GooseUITest`
- **Solitaire**: `SolitaireUITest`

### 4. Desktop Client Tests (`jgame-client-java`)
- `ClientDiscoveryTest` (verifies local game instantiation)
- `ClientUITest` (verifies JavaFX startup and automatic offline fallback)

---

## Writing UI Tests (TestFX)

- Extend `BaseUITest` (from `jgame-core` test-jar) for JavaFX lifecycle management.
- Avoid `Thread.sleep()` — use TestFX `WaitForAsyncUtils.waitForFxEvents()`.
- Ensure JavaFX panels cancel pending animations (`TranslateTransition`) and background `Task`s when detached from the scene or reset via `New Game`, preventing delayed exceptions across tests.

---

## Troubleshooting

- **Missing updated module classes when running `-pl`**: Run `mvn install -DskipTests -pl jgame-core` (or build from the root) before running single-module tests on downstream modules.
- **Headless mode**: Pass `-Dtestfx.headless=true -Dheadless=true` in CI environments without a display server.
