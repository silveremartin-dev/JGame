package org.jgame.logic.games.solitaire;

import org.jgame.parts.decks.Deck;
import org.jgame.parts.cards.Card;
import org.jgame.parts.cards.Rank;
import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

/**
 * Simplistic Klondike Solitaire logic.
 */
public class SolitaireRules extends org.jgame.logic.games.AbstractBoardGame {

    private Deck deck;
    private List<Stack<Card>> tableaus;
    private List<Stack<Card>> foundations;
    private Stack<Card> waste;
    private int scoreValue = 0;
    private long startTime;

    public SolitaireRules() {
        super("Solitaire", "1.0", "Classic Klondike Solitaire");
        initializeGameLogic();
    }

    @Override
    public void initialize() {
        // Implementation of initialization
        initializeGameLogic();
    }

    // Kept for backward compatibility/direct calling
    public void initializeGame() {
        initialize();
    }

    private void initializeGameLogic() {
        deck = new Deck();
        deck.shuffle();

        tableaus = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            tableaus.add(new Stack<>());
        }

        foundations = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            foundations.add(new Stack<>());
        }

        waste = new Stack<>();
        scoreValue = 0;
        startTime = System.currentTimeMillis();

        // Deal logic (simplified)
        for (int i = 0; i < 7; i++) {
            for (int j = i; j < 7; j++) {
                if (deck.isEmpty())
                    break;
                Card c = deck.draw();
                if (i == j)
                    c.setFaceUp(true);
                tableaus.get(j).push(c);
            }
        }
    }

    // Example move logic (would need full implementation)
    public boolean moveCardToFoundation(int tableauIndex, int foundationIndex) {
        if (tableauIndex < 0 || tableauIndex >= tableaus.size()
                || foundationIndex < 0 || foundationIndex >= foundations.size()) {
            return false;
        }
        Stack<Card> tableau = tableaus.get(tableauIndex);
        if (tableau.isEmpty())
            return false;

        Card card = tableau.peek();
        Stack<Card> foundation = foundations.get(foundationIndex);

        if (canMoveToFoundation(card, foundation)) {
            foundation.push(tableau.pop());
            scoreValue += 10;
            if (!tableau.isEmpty() && !tableau.peek().isFaceUp()) {
                tableau.peek().setFaceUp(true);
                scoreValue += 5;
            }
            return true;
        }
        return false;
    }

    private boolean canMoveToFoundation(Card card, Stack<Card> foundation) {
        if (foundation.isEmpty()) {
            return card.getRank() == Rank.ACE;
        }
        Card top = foundation.peek();
        return top.getSuit() == card.getSuit() &&
                top.getRank().getValue() + 1 == card.getRank().getValue();
    }

    /**
     * Draw card from deck to waste pile.
     * 
     * @return true if successful
     */
    public boolean drawToWaste() {
        if (deck.isEmpty()) {
            if (waste.isEmpty())
                return false;
            // Recycle only the cards currently in waste back to stock (face down)
            while (!waste.isEmpty()) {
                Card recycled = waste.pop();
                recycled.setFaceUp(false);
                deck.push(recycled);
            }
            return true;
        }

        Card card = deck.draw();
        card.setFaceUp(true);
        waste.push(card);
        return true;
    }

    public void flipTableauCard(int index) {
        if (index < 0 || index >= tableaus.size()) {
            return;
        }
        Stack<Card> s = tableaus.get(index);
        if (!s.isEmpty() && !s.peek().isFaceUp()) {
            s.peek().setFaceUp(true);
            scoreValue += 5;
        }
    }

    public boolean moveWasteToTableau(int tableauIndex) {
        if (waste.isEmpty() || tableauIndex < 0 || tableauIndex >= tableaus.size())
            return false;
        Card c = waste.peek();
        Stack<Card> t = tableaus.get(tableauIndex);
        if (canMoveToTableau(c, t)) {
            t.push(waste.pop());
            scoreValue += 5;
            return true;
        }
        return false;
    }

    public boolean moveWasteToFoundation(int foundationIndex) {
        if (waste.isEmpty() || foundationIndex < 0 || foundationIndex >= foundations.size())
            return false;
        Card c = waste.peek();
        Stack<Card> f = foundations.get(foundationIndex);
        if (canMoveToFoundation(c, f)) {
            f.push(waste.pop());
            scoreValue += 10;
            return true;
        }
        return false;
    }

    public boolean moveTableauToTableau(int fromIndex, int cardIndex, int toIndex) {
        Stack<Card> from = tableaus.get(fromIndex);
        Stack<Card> to = tableaus.get(toIndex);
        if (from.isEmpty() || cardIndex < 0 || cardIndex >= from.size())
            return false;

        Card bottomCard = from.get(cardIndex);
        if (!bottomCard.isFaceUp())
            return false;

        if (canMoveToTableau(bottomCard, to)) {
            List<Card> moveList = new ArrayList<>(from.subList(cardIndex, from.size()));
            from.setSize(cardIndex); // Remove moved cards
            to.addAll(moveList);
            if (!from.isEmpty() && !from.peek().isFaceUp()) {
                // We don't auto-flip here, usually it's manual click or handled by UI
            }
            return true;
        }
        return false;
    }

    public boolean moveTableauToFoundation(int tableauIndex, int foundationIndex) {
        return moveCardToFoundation(tableauIndex, foundationIndex);
    }

    public boolean moveFoundationToTableau(int foundationIndex, int tableauIndex) {
        Stack<Card> f = foundations.get(foundationIndex);
        Stack<Card> t = tableaus.get(tableauIndex);
        if (f.isEmpty())
            return false;
        Card c = f.peek();
        if (canMoveToTableau(c, t)) {
            t.push(f.pop());
            return true;
        }
        return false;
    }

    @Override
    public org.jgame.parts.BoardInterface getBoard() {
        return null;
    }

    @Override
    public org.jgame.parts.PlayerInterface getWinner() {
        return isFinished() ? (getPlayers().isEmpty() ? null : getPlayers().get(0)) : null;
    }

    public boolean canAutoComplete() {
        if (!deck.isEmpty() || !waste.isEmpty())
            return false;
        for (Stack<Card> tableau : tableaus) {
            for (Card c : tableau) {
                if (!c.isFaceUp())
                    return false;
            }
        }
        return true;
    }

    public void autoComplete() {
        if (!canAutoComplete())
            return;

        while (!isFinished()) {
            boolean moved = false;
            for (int i = 0; i < 7; i++) {
                int bestFoundation = findBestFoundation(i);
                if (bestFoundation >= 0 && moveCardToFoundation(i, bestFoundation)) {
                    moved = true;
                }
            }
            if (!moved)
                break; // Should not happen if canAutoComplete is true
        }
    }

    private int findBestFoundation(int tableauIndex) {
        if (tableaus.get(tableauIndex).isEmpty())
            return -1;
        Card c = tableaus.get(tableauIndex).peek();
        for (int i = 0; i < 4; i++) {
            if (canMoveToFoundation(c, foundations.get(i)))
                return i;
        }
        return -1;
    }

    @Override
    public boolean isFinished() {
        if (foundations == null)
            return false;
        for (Stack<Card> foundation : foundations) {
            if (foundation.size() != 13)
                return false;
        }
        return true;
    }

    @Override
    public org.jgame.logic.ScoreInterface getScore(org.jgame.parts.PlayerInterface player) {
        return new org.jgame.logic.ScoreInterface() {
            @Override
            public Object getScoreValue() {
                return scoreValue;
            }

            @Override
            public int compareTo(org.jgame.logic.ScoreInterface o) {
                return Integer.compare(scoreValue, (int) o.getScoreValue());
            }
        };
    }

    public long getElapsedTime() {
        if (startTime == 0)
            return 0;
        return (System.currentTimeMillis() - startTime) / 1000;
    }

    @Override
    public void executeAction(org.jgame.parts.PlayerInterface player, org.jgame.logic.ActionInterface action) {
        if (!(action instanceof SolitaireAction sa))
            return;

        switch (sa.type) {
            case "DRAW" -> drawToWaste();
            case "MOVE_WASTE_TO_FOUNDATION" -> {
                if (sa.from != null) {
                    moveWasteToFoundation(sa.from);
                }
            }
            case "MOVE_WASTE_TO_TABLEAU" -> {
                if (sa.from != null) {
                    moveWasteToTableau(sa.from);
                }
            }
            case "MOVE_TABLEAU_TO_FOUNDATION" -> {
                if (sa.from != null && sa.to != null) {
                    moveCardToFoundation(sa.from, sa.to);
                }
            }
            case "MOVE_TABLEAU_TO_TABLEAU" -> {
                if (sa.from != null && sa.to != null) {
                    moveTableauToTableau(sa.from, sa.to);
                }
            }
        }
    }

    private void moveTableauToTableau(int fromIndex, int toIndex) {
        if (fromIndex < 0 || fromIndex >= tableaus.size() || toIndex < 0 || toIndex >= tableaus.size()) {
            return;
        }
        Stack<Card> from = tableaus.get(fromIndex);
        if (from.isEmpty())
            return;
        if (moveTableauToTableau(fromIndex, from.size() - 1, toIndex)) {
            if (!from.isEmpty() && !from.peek().isFaceUp()) {
                from.peek().setFaceUp(true);
                scoreValue += 5;
            }
        }
    }

    @Override
    public java.util.Set<org.jgame.logic.ActionInterface> getLegalActions(org.jgame.parts.PlayerInterface player) {
        java.util.Set<org.jgame.logic.ActionInterface> actions = new java.util.HashSet<>();

        // 1. Draw from deck
        if (!deck.isEmpty() || !waste.isEmpty()) {
            actions.add(new SolitaireAction("DRAW", null, null));
        }

        // 2. Move from waste
        if (!waste.isEmpty()) {
            Card c = waste.peek();
            // To foundations
            for (int i = 0; i < 4; i++) {
                if (canMoveToFoundation(c, foundations.get(i))) {
                    actions.add(new SolitaireAction("MOVE_WASTE_TO_FOUNDATION", i, null));
                }
            }
            // To tableaus
            for (int i = 0; i < 7; i++) {
                if (canMoveToTableau(c, tableaus.get(i))) {
                    actions.add(new SolitaireAction("MOVE_WASTE_TO_TABLEAU", i, null));
                }
            }
        }

        // 3. Move between tableaus
        for (int i = 0; i < 7; i++) {
            Stack<Card> source = tableaus.get(i);
            if (source.isEmpty())
                continue;

            // Try moving single card or sequence
            // Simplified: only top card for now
            Card c = source.peek();

            // To foundations
            for (int j = 0; j < 4; j++) {
                if (canMoveToFoundation(c, foundations.get(j))) {
                    actions.add(new SolitaireAction("MOVE_TABLEAU_TO_FOUNDATION", i, j));
                }
            }

            // To other tableaus
            for (int j = 0; j < 7; j++) {
                if (i == j)
                    continue;
                if (canMoveToTableau(c, tableaus.get(j))) {
                    actions.add(new SolitaireAction("MOVE_TABLEAU_TO_TABLEAU", i, j));
                }
            }
        }

        return actions;
    }

    private boolean canMoveToTableau(Card card, Stack<Card> tableau) {
        if (tableau.isEmpty()) {
            return card.getRank() == Rank.KING;
        }
        Card top = tableau.peek();
        if (!top.isFaceUp()) {
            return false;
        }
        // Alternating color and rank-1
        return isOppositeColor(card, top) &&
                top.getRank().getValue() == card.getRank().getValue() + 1;
    }

    private boolean isOppositeColor(Card c1, Card c2) {
        boolean c1Red = c1.getSuit() == org.jgame.parts.cards.Suit.DIAMONDS ||
                c1.getSuit() == org.jgame.parts.cards.Suit.HEARTS;
        boolean c2Red = c2.getSuit() == org.jgame.parts.cards.Suit.DIAMONDS ||
                c2.getSuit() == org.jgame.parts.cards.Suit.HEARTS;
        return c1Red != c2Red;
    }

    @Override
    public org.jgame.logic.engine.GameState toGameState() {
        java.util.Map<String, Object> boardState = new java.util.HashMap<>();
        boardState.put("foundation", foundations);
        boardState.put("tableau", tableaus);
        boardState.put("waste", waste);
        boardState.put("deckSize", deck.size());

        List<org.jgame.logic.engine.GameAction> engineActions = new ArrayList<>();
        for (org.jgame.logic.ActionInterface action : getLegalActions(null)) {
            if (action instanceof SolitaireAction sa) {
                engineActions.add(sa.toEngineAction("system"));
            }
        }

        return new org.jgame.logic.engine.GameState(
                "solitaire",
                "local",
                List.of("player"),
                0,
                1,
                isFinished() ? org.jgame.logic.engine.GameState.GamePhase.FINISHED
                        : org.jgame.logic.engine.GameState.GamePhase.PLAYING,
                boardState,
                java.util.Map.of(),
                engineActions,
                java.util.List.of(),
                java.time.Instant.now(),
                java.time.Instant.now());
    }

    public List<Stack<Card>> getTableaus() {
        return tableaus;
    }

    public List<Stack<Card>> getFoundations() {
        return foundations;
    }

    public Stack<Card> getWaste() {
        return waste;
    }

    public Deck getDeck() {
        return deck;
    }

    /**
     * Internal class for Solitaire actions.
     */
    public static class SolitaireAction implements org.jgame.logic.ActionInterface {
        public final String type;
        public final Integer from;
        public final Integer to;

        public SolitaireAction(String type, Integer from, Integer to) {
            this.type = type;
            this.from = from;
            this.to = to;
        }

        @Override
        public void applyRule(org.jgame.logic.Rule rule, List<Object> parameters) {
            // Not used in this simplified model
        }

        public org.jgame.logic.engine.GameAction toEngineAction(String playerId) {
            java.util.Map<String, Object> params = new java.util.HashMap<>();
            if (from != null)
                params.put("from", from);
            if (to != null)
                params.put("to", to);
            return org.jgame.logic.engine.GameAction.create(playerId, type, params);
        }

        @Override
        public String toString() {
            return type + (from != null ? " from " + from : "") + (to != null ? " to " + to : "");
        }
    }
}
