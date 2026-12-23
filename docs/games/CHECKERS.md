# Checkers — Game Documentation

**Module**: `jgame-games/jgame-game-checkers`

![Checkers in action](../images/checkers-javafx.png)

---

## Overview

Classic two-player Checkers (Draughts) implementation with mandatory capture enforcement, multi-jump chains, king promotion, animated JavaFX UI (`CheckersFXPanel`), Swing panel (`CheckersPanel`), and Minimax / Random AI opponents.

---

## Rules Supported

- **Regular Pieces**: Move diagonally forward one square on dark squares.
- **Mandatory Captures**: When any jump capture is available, non-capturing moves are rejected.
- **Multi-Jump Chains**: If a capturing piece can jump again, the turn continues and only further captures by that same piece are permitted.
- **King Promotion**: Reaching the opposite back rank promotes the piece to a King (capable of moving and capturing in all 4 diagonal directions).
- **Win Conditions**: Capturing all opponent pieces or blocking the opponent from making any legal move.

---

## Key Classes

### `CheckersRules` (`org.jgame.logic.games.checkers`)

Extends `AbstractBoardGame`.

```java
CheckersRules checkers = new CheckersRules();
checkers.addPlayer(new GameUser("Player 1"));
checkers.addPlayer(new GameUser("Player 2"));

checkers.makeMove(new CheckersMove(2, 1, 3, 2));
```

| Method | Description |
|---|---|
| `initGame()` / `initializeGame()` | Resets the 8×8 board with 12 pieces per player |
| `isValidMove(CheckersMove)` | Enforces board bounds, direction, mandatory jumps, and multi-jump chain lock |
| `makeMove(CheckersMove)` | Executes move/capture, handles multi-jump continuation and king promotion |
| `getMandatoryJumps()` | Lists all available jump captures for the active player |
| `getAllLegalMoves()` | Returns all legal moves (restricted to mandatory jumps or active multi-jump piece) |
| `loadBoardFromState(GameState)` | Reconstructs board and piece lists cleanly for AI search |

### `CheckersMinimaxAI`

Extends `MinimaxAI` with perspective-aware evaluation (regular piece = 100, King = 300) and multi-jump ply awareness.

### `CheckersFXPanel`

JavaFX `BorderPane` rendering the 8×8 board, piece sprites, animated moves with safe reset cancellation, and asynchronous AI turns.
