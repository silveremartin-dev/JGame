# Chess — Game Documentation

**Module**: `jgame-games/jgame-game-chess`

![Chess in action](../images/chess-javafx.png)

---

## Overview

Classic two-player Chess implementation with full rule enforcement, animated JavaFX UI (`ChessFXPanel`), Swing plugin panel (`ChessPanel`), and pluggable AI opponents (`ChessMinimaxAI` with Alpha-Beta pruning and `RandomAI`).

---

## Rules Supported

- **Standard Piece Movement**: King, Queen, Rook, Bishop, Knight, Pawn.
- **Special Moves**:
  - **Castling** (kingside and queenside): Validates unmoved King and Rook, intact corner Rook, clear path, not in check, and not passing through check.
  - **En Passant**: Validated including discovered-check simulation.
  - **Pawn Promotion**: Promotes to Queen, Rook, Bishop, or Knight upon reaching the 8th/1st rank.
- **Game End Detection**: Check, Checkmate, Stalemate, and Resignation.

---

## Key Classes

### `ChessRules` (`org.jgame.logic.games.chess`)

Extends `AbstractBoardGame`.

```java
ChessRules chess = new ChessRules();
chess.addPlayer(new GameUser("White"));
chess.addPlayer(new GameUser("Black"));

// Execute moves with ChessMove(fromRow, fromCol, toRow, toCol)
chess.makeMove(new ChessMove(6, 4, 4, 4)); // e2 -> e4
chess.makeMove(new ChessMove(1, 4, 3, 4)); // e7 -> e5
```

| Method | Description |
|---|---|
| `initialize()` / `initializeGame()` | Resets board, turn, castling rights, and game-over state |
| `isValidMove(ChessMove)` | Validates piece movement, promotion rules, and king safety |
| `makeMove(ChessMove)` | Executes move, updates special-move state, switches turn, checks game end |
| `isInCheck(ChessPiece.Color)` | Returns `true` if the specified color's king is under attack |
| `isFinished()` / `getWinner()` | Checks game termination and winner (`null` on stalemate) |
| `toGameState()` | Serializes current board, turn, check status, and legal actions for AI |

### `ChessMinimaxAI`

Extends `MinimaxAI` with perspective-aware material + checkmate/stalemate evaluation (supports playing as either White or Black).

### `ChessFXPanel`

JavaFX `BorderPane` rendering the 8×8 board, piece sprites, move animations (`TranslateTransition`), promotion dialog, New Game / Resign controls, and asynchronous AI turn execution.
