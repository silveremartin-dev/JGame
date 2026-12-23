package org.jgame.logic.games.checkers;

import org.jgame.ai.MinimaxAI;
import org.jgame.logic.engine.GameAction;
import org.jgame.logic.engine.GameState;
import org.jgame.model.GameUser;

import java.util.Map;

/**
 * Checkers-specific Minimax AI implementation.
 */
public class CheckersMinimaxAI extends MinimaxAI {

    public CheckersMinimaxAI(int depth) {
        super("Checkers Minimax", depth);
    }

    @Override
    protected int evaluate(GameState state) {
        int player1Value = 0;
        int player2Value = 0;

        for (Map.Entry<String, Object> entry : state.boardState().entrySet()) {
            String val = (String) entry.getValue();
            String[] parts = val.split(":");
            int player = Integer.parseInt(parts[0]);
            boolean isKing = Boolean.parseBoolean(parts[1]);

            int pieceValue = isKing ? 300 : 100;

            if (player == 1) {
                player1Value += pieceValue;
            } else {
                player2Value += pieceValue;
            }
        }

        int player1Advantage = player1Value - player2Value;
        return (getRootPlayerIndex() == 0) ? player1Advantage : -player1Advantage;
    }

    @Override
    protected GameState applyMove(GameState state, GameAction action) {
        CheckersRules rules = new CheckersRules();
        rules.addPlayer(new GameUser("Player 1"));
        rules.addPlayer(new GameUser("Player 2"));
        rules.loadBoardFromState(state);

        int fromRow = ((Number) action.parameters().get("fromRow")).intValue();
        int fromCol = ((Number) action.parameters().get("fromCol")).intValue();
        int toRow = ((Number) action.parameters().get("toRow")).intValue();
        int toCol = ((Number) action.parameters().get("toCol")).intValue();

        rules.makeMove(new CheckersMove(fromRow, fromCol, toRow, toCol));

        return rules.toGameState();
    }
}
