package com.frenziedsword.game;

import java.util.HashSet;
import java.util.Set;

public class GameState {
    private final Set<String> usedWords = new HashSet<>();
    private char requiredLetter;
    private final char startingLetter;

    public GameState(char startingLetter) {
        this.startingLetter = Character.toLowerCase(startingLetter);
        this.requiredLetter = this.startingLetter;
    }

    public char getStartingLetter() {
        return startingLetter;
    }

    public boolean recordWord(String word) {
        return usedWords.add(word.toLowerCase().trim());
    }
    public int wordsCount() {
        return usedWords.size();
    }
    public boolean isUsed(String word) {
        return usedWords.contains(word.toLowerCase().trim());
    }
    public void updateRequiredLetter(String word) {
        this.requiredLetter = Character.toLowerCase(word.charAt(word.length() - 1));
    }
    public char getRequiredLetter() {
        return requiredLetter;
    }
}
