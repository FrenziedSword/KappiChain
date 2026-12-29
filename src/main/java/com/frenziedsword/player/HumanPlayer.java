package com.frenziedsword.player;

import com.frenziedsword.game.GameState;

import java.util.Scanner;

public class HumanPlayer extends Player {
    private final Scanner scanner;
    public HumanPlayer(String name, Scanner scanner) {
        super(name);
        this.scanner = scanner;
    }
    @Override
    public String makeMove(
            char requiredLetter,
            GameState gameState,
            int requiredLength) {
        IO.println(getName()+", your required letter is: "+requiredLetter);
        IO.println("Minimum word Length: " + requiredLength);
        IO.println("Enter your word: ");
        return scanner.nextLine().trim(); //trim() is used to remove blank spaces before or after words
    }
}
