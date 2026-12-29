package com.frenziedsword.game;

import com.frenziedsword.dictionary.Dictionary;

import java.io.IOException;

public class GameRules {

    private final GameMode mode;
    private final char startingLetter;
    private int currentRound = 1;
    private int roundsAtCurrentSetting = 0;
    private int requiredWordLength;
    private int turnTimeLimit = 40;

    private ProgressionPhase phase;

    public GameRules(GameMode mode, char startingLetter) {
        this.mode = mode;
        this.startingLetter = Character.toLowerCase(startingLetter);

        if (mode == GameMode.HARD) {
            requiredWordLength = 10;
            phase = ProgressionPhase.TIME_LIMIT;
        } else {
            requiredWordLength = 3;
            phase = ProgressionPhase.WORD_LENGTH;
        }
    }

    public enum ProgressionPhase {
        WORD_LENGTH,
        TIME_LIMIT
    }


    public int getRequiredLength() {
        return requiredWordLength;
    }

    public int getCurrentRound() {
        return currentRound;
    }

    public int getTurnTimeLimit() {
        return turnTimeLimit;
    }

    public ProgressionPhase getPhase() {
        return phase;
    }

    public GameMode getMode() {
        return mode;
    }

    public char getStartingLetter() {
        return startingLetter;
    }

    public char getRequiredLetter(GameState state) {
        if (mode == GameMode.CFL) {
            return startingLetter;
        }

        return state.getRequiredLetter();
    }

    public void completeRound() {
        roundsAtCurrentSetting++;

        if (roundsAtCurrentSetting == 2) {
            advanceProgression();
            roundsAtCurrentSetting = 0;
        }

        currentRound++;
    }

    private void advanceProgression() {

        if (mode == GameMode.HARD) {
            if (turnTimeLimit > 20) {
                turnTimeLimit -= 5;
            }
            return;
        }

        if (phase == ProgressionPhase.WORD_LENGTH) {

            if (requiredWordLength < 10) {
                requiredWordLength++;
                phase = ProgressionPhase.TIME_LIMIT;
                return;
            }

            if (turnTimeLimit > 20) {
                turnTimeLimit -= 5;
            }

        } else {

            if (turnTimeLimit > 20) {
                turnTimeLimit -= 5;
                phase = ProgressionPhase.WORD_LENGTH;
                return;
            }

            if (requiredWordLength < 10) {
                requiredWordLength++;
                phase = ProgressionPhase.TIME_LIMIT;
            }
        }
    }
}
