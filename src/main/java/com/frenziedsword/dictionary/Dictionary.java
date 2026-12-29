package com.frenziedsword.dictionary;

import com.frenziedsword.game.GameState;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class Dictionary {
    private final Set<String> words = new HashSet<>();
    private final Map<Character, List<String>> wordsByLetter = new HashMap<>();
    //InputStream
    //BufferedReader
    //InputStreamReader
    public Dictionary() throws IOException {
        Path dictPath = Path.of(
                System.getenv().getOrDefault(
                        "DICTIONARY_PATH",
                        "data/Collins Scrabble Words (2019).txt"
                )
        );
        if (!Files.exists(dictPath)) {
            throw new IOException("Dictionary file not found at: " + dictPath.toAbsolutePath());
        }
        try (BufferedReader bufferedReader = Files.newBufferedReader(dictPath, StandardCharsets.UTF_8)) {
            String line;
            while ((line = bufferedReader.readLine()) != null) {
                String word = line.trim().toLowerCase(Locale.ROOT);
                if (!word.isEmpty()) {
                    words.add(word);
                    wordsByLetter.computeIfAbsent(word.charAt(0), k -> new ArrayList<>()).add(word);
                }
            }
        }
    }
    //CHECKS IF PROVIDED WORD IS AVAILABLE
    public boolean contains(String word) {
        if (word == null || word.isBlank()) {
            return false;
        }
        return words.contains(word.trim().toLowerCase(Locale.ROOT));
    }
    //RETURNS NUMBER OF WORDS
    public int size() {
        return words.size();
    }

    //TAKES ALL WORDS' ITS 1ST LETTER
    public List<String> findWords(char requiredLetter) {
        return wordsByLetter.getOrDefault(Character.toLowerCase(requiredLetter), Collections.emptyList());
    }

    //CHECKS FOR UNUSED WORD
    public String findUnusedWord(char requiredLetter, GameState gameState, int minimumLength) {
        List<String> candidates = findWords(requiredLetter);

        if (candidates == null) {
            return null;
        }
        for (String word : candidates) {
            //IF WORD IN GAME STATE IS 'NOT' USED, RETURN WORD
            if (word.length() >= minimumLength && !gameState.isUsed(word)) {
                return word;
            }
        }
        return null;
    }

    public char getRandomStartingLetter(int minimumLength) {
        List<Character> availableLetters = wordsByLetter.entrySet()
                .stream()
                .filter(entry -> entry.getValue()
                        .stream().anyMatch(word -> word.
                                length() >= minimumLength))
                .map(Map.Entry::getKey).toList();
        if (availableLetters.isEmpty()) {
            throw new IllegalStateException(
                    "No starting letters available."
            );
        }

        return availableLetters.get(
                new Random().nextInt(availableLetters.size())
        );
    }
}
