
package com.frenziedsword.game;

import com.frenziedsword.dictionary.Dictionary;

import java.util.Locale;

public class WordValidator {

    private final Dictionary dictionary;
    private final GameState state;
    private final GameRules rules;

    public WordValidator(
            Dictionary dictionary,
            GameState state,
            GameRules rules) {

        this.dictionary = dictionary;
        this.state = state;
        this.rules = rules;
    }

    public boolean isInDictionary(String word) {
        return dictionary.contains(word);
    }

    public boolean startsWithRequiredLetter(String word) {

        if (word == null || word.isEmpty()) {
            return false;
        }

        return Character.toLowerCase(word.charAt(0))
                == rules.getRequiredLetter(state);
    }

    public boolean isAlreadyUsed(String word) {
        return state.isUsed(word);
    }

    public boolean minimumWordLength(String word) {
        return word.length() >= rules.getRequiredLength();
    }

    public boolean isValid(String word) {

        if (word == null || word.isBlank()) {
            return false;
        }

        word = word.trim().toLowerCase(Locale.ROOT);

        return isInDictionary(word)
                && startsWithRequiredLetter(word)
                && !isAlreadyUsed(word)
                && minimumWordLength(word);
    }
}

