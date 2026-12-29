package com.frenziedsword.game;

import com.frenziedsword.dictionary.Dictionary;
import com.frenziedsword.player.HumanPlayer;
import com.frenziedsword.player.Player;
import com.frenziedsword.player.VirtualPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class GameLobby {
    private final List<Player> players = new ArrayList<>();
    private final Scanner scanner;
    private final Dictionary dictionary;
    private final VirtualPlayer bot;
    private GameEngine gameEngine;

    public GameLobby(Scanner scanner, Dictionary dictionary) {
        this.scanner = scanner;
        this.dictionary = dictionary;
        this.bot = new VirtualPlayer("WordChain AI Player", dictionary);
    }

    public void join(String playerName) {
        HumanPlayer player = new HumanPlayer(playerName, scanner);
        players.add(player);
    }

    public List<Player> getPlayers() {
        return players;
    }

    public GameEngine getGameEngine() {
        return gameEngine;
    }

    public void handleCommand(String command) {
        command = command.trim().toLowerCase();
        switch (command) {
            case "/join" -> {
                System.out.print("Enter player name: ");
                String playerName = scanner.nextLine().trim();
                if (playerName.isBlank()) {
                    System.out.println("Invalid player name!");
                    return;
                }
                join(playerName);
                System.out.println(playerName + " joined the game!");
            }
            case "/joinbot" -> {
                if (players.contains(bot)) {
                    System.out.println("Your mate's already in-game!");
                } else {
                    players.add(bot);
                    System.out.println(
                            "Your best mate has joined the game!"
                    );
                }
            }
            case "/players" -> {
                if (players.isEmpty()) {
                    System.out.println("No players!");
                } else {
                    System.out.println("Players in lobby:");
                    for (Player player : players) {
                        System.out.println("- " + player.getName());
                    }
                }
            }
            case "/startclassic" -> {
                gameEngine = createGame(GameMode.CLASSIC);
            }
            case "/starthard" -> {
                gameEngine = createGame(GameMode.HARD);
            }
            case "/startcfl" -> {
                gameEngine = createGame(GameMode.CFL);
            }
            default -> System.out.println("Unknown command!");
        }
    }
    public GameEngine createGame(GameMode mode) {

        if (players.size() < 2) {
            System.out.println(
                    "At least 2 players are required to start!");
            return null;
        }

        int minimumLength = (mode == GameMode.HARD) ? 10:3;
        char startingLetter = dictionary
                .getRandomStartingLetter(minimumLength);
        GameState state = new GameState(startingLetter);
        GameRules rules = new GameRules(mode, startingLetter);
        WordValidator validator = new WordValidator(dictionary ,state, rules);
        IO.println("Starting mode: " + mode);
        IO.println("Starting letter: " + startingLetter);

        return new GameEngine(
                state,
                players,
                validator,
                rules
        );
    }
}
