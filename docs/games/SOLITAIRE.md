# Solitaire (Klondike) — Game Documentation

**Module**: `jgame-games/jgame-game-solitaire`

![Klondike Solitaire in action](../images/solitaire-javafx.png)

---

## Overview

Classic single-player **Klondike Solitaire** with 7 tableau columns, 4 suit foundations, stock/waste recycling, scoring, elapsed-time tracking, hint solver (`SolitaireSolver`), auto-complete, JavaFX UI (`SolitaireFXPanel`), and playable web client implementation (`jgame-client-web/src/js/games/solitaire.js`).

---

## Rules Supported

- **Setup**: 7 tableau piles (1 to 7 cards, top card face-up), remaining 24 cards in the stock pile, 4 empty foundations.
- **Stock & Waste**: Click stock to draw a card face-up to waste; when stock is empty, waste cards are recycled back into stock face-down.
- **Foundations**: Build ascending from Ace to King by matching suit (+10 pts).
- **Tableaus**: Build descending in alternating colors (red/black) on face-up cards; empty columns accept Kings (+5 pts). Revealing a face-down tableau card awards +5 pts.
- **Auto-Complete**: Available once stock and waste are empty and all tableau cards are face-up.

---

## Key Classes

### `SolitaireRules` (`org.jgame.logic.games.solitaire`)

Extends `AbstractCardGame`.

```java
SolitaireRules solitaire = new SolitaireRules();
solitaire.addPlayer(new GameUser("Player"));
solitaire.initializeGame();

solitaire.drawToWaste();
solitaire.moveWasteToFoundation(0);
```

| Method | Description |
|---|---|
| `initializeGame()` | Shuffles a 52-card deck and deals the 7 tableau piles |
| `drawToWaste()` | Draws from stock to waste, or recycles waste back into stock |
| `moveWasteToFoundation(int)` | Moves top waste card to foundation if legal |
| `moveWasteToTableau(int)` | Moves top waste card to tableau if legal |
| `moveTableauToTableau(int, int, int)` | Moves a face-up card stack between tableaus |
| `moveCardToFoundation(int, int)` | Moves top tableau card to foundation |
| `canAutoComplete()` / `autoComplete()` | Completes the game when all cards are revealed |
| `isFinished()` | Returns `true` when all 4 foundations hold 13 cards |

### `SolitaireFXPanel`

JavaFX `BorderPane` rendering the green felt table, card sprites, click-to-move and drag-and-drop interactions (including empty King columns), live score, timer, Hint, and New Game controls.
