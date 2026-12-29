package com.frenziedsword.player;

import com.frenziedsword.game.GameState;

public abstract class Player {
    private final String name;

    public Player(String name) {
        this.name = name;
    }
    public String getName() {
        return name;
    }
    public abstract String makeMove(
            char requiredLetter,
            GameState gameState,
            int requiredLength
    );
}
