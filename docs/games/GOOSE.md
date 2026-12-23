# Game of the Goose — Game Documentation

**Module**: `jgame-games/jgame-game-goose`

![Game of the Goose in action](../images/goose-javafx.png)

---

## Overview

Classic **Game of the Goose (Jeu de l'Oie)** — a dice-based racing board game for 2 to 6 players on a 63-square track with special hazard and bonus tiles, JavaFX UI (`GooseFXPanel`), and Swing panel (`GoosePanel`).

---

## Rules Supported

- **Objective**: Be the first player to land **exactly** on square 63. Overshooting 63 bounces backward by the excess count.
- **First-Turn Rolls**: Rolling `6+3` advances directly to square `26`; rolling `5+4` advances directly to square `53`.
- **Deadlock Protection**: If all players become trapped in Well/Prison simultaneously, trapped players are automatically released so the game can continue.

### Special Squares

| Square | Type | Effect |
|---|---|---|
| `6` | Bridge | Jump forward to square `12` |
| `9, 18, 27, 36, 45, 54` | Goose | Move again by the same dice roll (forward or backward when bouncing) |
| `19` | Inn | Skip 1 turn |
| `31` | Well | Wait until another player lands here to swap places |
| `42` | Labyrinth | Go back to square `30` |
| `52` | Prison | Wait until another player lands here to swap places |
| `58` | Death | Return to square `1` |
| `63` | Finish | Exact landing wins the game |

---

## Key Classes

### `GooseRules` (`org.jgame.logic.games.goose`)

Extends `AbstractBoardGame`.

```java
GooseRules goose = new GooseRules();
goose.addPlayer(new GameUser("Alice"));
goose.addPlayer(new GameUser("Bob"));
goose.startGame();

goose.nextTurn();
```

| Method | Description |
|---|---|
| `startGame()` | Resets turn counters, winner/finished state, and places all players at square 1 |
| `nextTurn()` | Rolls 2d6 for the active player, applies special tiles & bounce-back, advances turn |
| `getPlayerPosition(int)` | Returns the 1-based square number for the given player index |
| `isFinished()` / `getWinner()` | Checks if a player reached square 63 |

### `GooseFXPanel`

JavaFX `BorderPane` rendering all 63 color-coded squares, localized tooltips, player tokens, Roll Dice and New Game buttons.
