
package com.frenziedsword.game;

import com.frenziedsword.player.Player;
import com.frenziedsword.player.VirtualPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class GameEngine {

    private int currentPlayerIndex;

    private final GameRules rules;
    private final GameState state;
    private final WordValidator valid;
    private final List<Player> players;

    public GameEngine(
            GameState state,
            List<Player> players,
            WordValidator valid,
            GameRules rules) {
        if (players == null || players.size() < 2) {
            throw new IllegalArgumentException(
                    "At least 2 players are required!");
        }
        this.state = state;
        this.players = new ArrayList<>(players);
        this.valid = valid;
        this.rules = rules;
        this.currentPlayerIndex =
                new Random().nextInt(this.players.size());
    }
    public Player getCurrentPlayer() {
        return players.get(currentPlayerIndex);
    }
    public void nextTurn() {
        currentPlayerIndex =
                (currentPlayerIndex + 1) % players.size();
    }
    public boolean playerMoves() {
        Player player = getCurrentPlayer();
        char requiredLetter = rules.getRequiredLetter(state);
        while (true) {
            String word = player.makeMove(
                    requiredLetter,
                    state,
                    rules.getRequiredLength()
            );
            if (word == null || word.isBlank()) {
                if (player instanceof VirtualPlayer) {
                    return false;
                }
                IO.println("Word cannot be empty!");
                continue;
            }
            if (!valid.isValid(word)) {
                IO.println("Invalid word! Try again.");
                continue;
            }
            state.recordWord(word);
            if (rules.getMode() != GameMode.CFL) {
                state.updateRequiredLetter(word);
            }
            IO.println("Valid word!");
            IO.println("Word played: " + word);
            return true;
        }
    }
    private void eliminateCurrentPlayer() {
        Player eliminated = players.remove(currentPlayerIndex);
        IO.println(
                eliminated.getName() + " has been eliminated!"
        );
        if (!players.isEmpty()
                && currentPlayerIndex >= players.size()) {
            currentPlayerIndex = 0;
        }
    }
    public void play() {
        IO.println("\n========== GAME STARTED ==========");
        IO.println(
                "Starting player: " + getCurrentPlayer().getName());
        IO.println(
                "Starting letter: " + rules.getStartingLetter());
        while (players.size() > 1) {
            IO.println("\n========== ROUND "
                    + rules.getCurrentRound() + " ==========");
            IO.println(
                    "Minimum word length: " + rules.getRequiredLength());
            IO.println(
                    "Turn time: " + rules.getTurnTimeLimit() + " seconds");
            int turnsRemaining = players.size();
            while (turnsRemaining > 0 && players.size() > 1) {
                Player player = getCurrentPlayer();
                IO.println("\n--------------------------------");
                IO.println("Current player: " + player.getName());
                IO.println(
                        "Required letter: " + rules.getRequiredLetter(state));
                boolean successfulMove = playerMoves();
                if (successfulMove) {
                    nextTurn();
                } else {
                    eliminateCurrentPlayer();
                }
                turnsRemaining--;
            }
            if (players.size() > 1) {
                rules.completeRound();
                IO.println("\nRound completed!");
            }
        }
        if (players.size() == 1) {
            IO.println("\n================================");
            IO.println(
                    "WINNER: " + players.get(0).getName());
            IO.println("================================");
        } else {
            IO.println("No winner!");
        }
    }
}
