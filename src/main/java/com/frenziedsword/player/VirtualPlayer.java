package com.frenziedsword.player;

import com.frenziedsword.dictionary.Dictionary;
import com.frenziedsword.game.GameState;

public class VirtualPlayer extends Player {
    private final Dictionary dictionary;
    public VirtualPlayer(String name, Dictionary dictionary) {
        super(name);
        this.dictionary = dictionary;
    }
    @Override
    public String makeMove(
            char requiredLetter,
            GameState gameState,
            int requiredLength) {
        String word = dictionary.findUnusedWord(
                requiredLetter,
                gameState,
                requiredLength
        );
        if(word == null) {
            return "";
        }
        IO.println(getName()+" selected: "+word);
        return word;
    }
}
