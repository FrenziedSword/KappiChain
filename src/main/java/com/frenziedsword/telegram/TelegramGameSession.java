package com.frenziedsword.telegram;

import com.frenziedsword.dictionary.Dictionary;
import com.frenziedsword.game.GameMode;
import com.frenziedsword.game.GameRules;
import com.frenziedsword.game.GameState;
import com.frenziedsword.game.WordValidator;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class TelegramGameSession {
    private static final int INITIAL_LOBBY_SECONDS = 60;
    private static final int MAX_SINGLE_EXTENSION = 120;
    private static final int MAX_TOTAL_EXTENSION = 300;

    private final long chatId;
    private final GameMode mode;
    private final Dictionary dictionary;
    private final TelegramClient client;
    private final ScheduledExecutorService scheduler;
    private final Runnable onFinished;
    private final List<TelegramPlayer> players = new ArrayList<>();
    private final Set<Long> membersWhoExtended = new HashSet<>();
    private final Set<Integer> announcedCountdowns = new HashSet<>();

    private long lobbyDeadline;
    private int totalExtensionSeconds;
    private boolean lobbyOpen = true;
    private boolean gameStarted;
    private boolean finished;
    private int currentPlayerIndex;
    private int turnsRemainingInRound;
    private GameRules rules;
    private GameState state;
    private WordValidator validator;
    private ScheduledFuture<?> turnFuture;
    private ScheduledFuture<?> lobbyTickerFuture;

    public TelegramGameSession(long chatId, GameMode mode, Dictionary dictionary,
                               TelegramClient client, ScheduledExecutorService scheduler,
                               Runnable onFinished) {
        this.chatId = chatId;
        this.mode = mode;
        this.dictionary = dictionary;
        this.client = client;
        this.scheduler = scheduler;
        this.onFinished = onFinished;
    }

    public synchronized boolean isFinished() { return finished; }

    public synchronized void openLobby() {
        lobbyDeadline = System.currentTimeMillis() + INITIAL_LOBBY_SECONDS * 1000L;
        send("A " + mode + " lobby is open!\nYou have 60 seconds to join.\nUse /join or /joinbot.\nThe game starts automatically when the lobby closes.");
        lobbyTickerFuture = scheduler.scheduleAtFixedRate(this::lobbyTick, 1, 1, TimeUnit.SECONDS);
    }

    private synchronized void lobbyTick() {
        if (!lobbyOpen || finished) return;
        long secondsLeft = Math.max(0, (lobbyDeadline - System.currentTimeMillis() + 999) / 1000);
        for (int mark : new int[]{30, 15, 10}) {
            if (secondsLeft <= mark && secondsLeft > 0 && announcedCountdowns.add(mark)) {
                send(mark + " seconds left to join.");
            }
        }
        if (secondsLeft == 0) closeLobbyAndStart();
    }

    public synchronized String join(long userId, String name) {
        if (!lobbyOpen) return "The lobby is closed.";
        if (findPlayer(userId) != null) return "You're already in the lobby.";
        players.add(new TelegramPlayer(userId, name, false));
        send(name + " joined the lobby.");
        return "";
    }

    public synchronized String joinBot() {
        if (!lobbyOpen) return "The lobby is closed.";
        if (players.stream().anyMatch(TelegramPlayer::isVirtual)) return "The virtual player has already joined.";
        players.add(new TelegramPlayer(null, "WordChain AI Player", true));
        send("WordChain AI Player joined the lobby.");
        return "";
    }

    public synchronized String leave(long userId) {
        if (!lobbyOpen) return "You can only leave while the lobby is open.";
        TelegramPlayer player = findPlayer(userId);
        if (player == null) return "You're not in this lobby.";
        players.remove(player);
        send(player.getName() + " left the lobby.");
        return "";
    }

    public synchronized String playersList() {
        if (players.isEmpty()) return "No players have joined yet.";
        StringBuilder result = new StringBuilder("Players in lobby (" + players.size() + "):\n");
        for (int i = 0; i < players.size(); i++) {
            result.append(i + 1).append(". ").append(players.get(i).getName()).append('\n');
        }
        return result.toString().trim();
    }

    public synchronized String extend(long userId, boolean admin, int seconds) {
        if (!lobbyOpen) return "The lobby is already closed.";
        if (totalExtensionSeconds >= MAX_TOTAL_EXTENSION) {
            return "Game can't be extended more than 300 seconds.";
        }
        if (seconds < 1 || seconds > MAX_SINGLE_EXTENSION) {
            return "An extension must be between 1 and 120 seconds.";
        }
        if (!admin && membersWhoExtended.contains(userId)) {
            return "The game can be extended more than once by an admin only.";
        }
        int remaining = MAX_TOTAL_EXTENSION - totalExtensionSeconds;
        if (seconds > remaining) {
            return "Only " + remaining + " seconds of extension time remain. Try /extend " + remaining + ".";
        }
        totalExtensionSeconds += seconds;
        lobbyDeadline += seconds * 1000L;
        announcedCountdowns.clear();
        if (!admin) membersWhoExtended.add(userId);
        send("Lobby extended by " + seconds + " seconds.");
        return "";
    }

    public synchronized String forceStart() {
        if (!lobbyOpen) return "The lobby is already closed.";
        closeLobbyAndStart();
        return "";
    }

    private TelegramPlayer findPlayer(long userId) {
        return players.stream().filter(p -> !p.isVirtual() && p.getTelegramUserId() == userId)
                .findFirst().orElse(null);
    }

    private void closeLobbyAndStart() {
        if (!lobbyOpen || finished) return;
        lobbyOpen = false;
        if (players.size() < 2) {
            send("The lobby closed, but at least 2 players are required. Game cancelled.");
            finish();
            return;
        }
        int minLength = mode == GameMode.HARD ? 10 : 3;
        char startingLetter = dictionary.getRandomStartingLetter(minLength);
        state = new GameState(startingLetter);
        rules = new GameRules(mode, startingLetter);
        validator = new WordValidator(dictionary, state, rules);
        currentPlayerIndex = 0;
        gameStarted = true;
        send("The lobby is closed. Game starting!\nMode: " + mode
                + "\nStarting letter: " + startingLetter
                + "\nPlayers: " + players.size());
        startRound();
    }

    private void startRound() {
        if (players.size() <= 1) { finishGame(); return; }
        turnsRemainingInRound = players.size();
        send("\nROUND " + rules.getCurrentRound() + "\nMinimum word length: "
                + rules.getRequiredLength() + "\nTurn time: " + rules.getTurnTimeLimit()
                + " seconds.");
        startTurn();
    }

    private synchronized void startTurn() {
        if (!gameStarted || finished) return;
        if (players.size() <= 1) { finishGame(); return; }
        if (turnsRemainingInRound <= 0) {
            rules.completeRound();
            startRound();
            return;
        }
        TelegramPlayer player = players.get(currentPlayerIndex);
        char required = rules.getRequiredLetter(state);
        send("It's " + player.getName() + "'s turn.\nRequired letter: " + required
                + "\nMinimum length: " + rules.getRequiredLength()
                + "\nYou have " + rules.getTurnTimeLimit() + " seconds. Send your word now.");
        if (turnFuture != null) turnFuture.cancel(false);
        turnFuture = scheduler.schedule(() -> eliminateCurrent("ran out of time"),
                rules.getTurnTimeLimit(), TimeUnit.SECONDS);
        if (player.isVirtual()) {
            scheduler.schedule(this::playBotTurn, 2, TimeUnit.SECONDS);
        }
    }

    public synchronized void acceptWord(long userId, String word) {
        if (!gameStarted || finished || players.isEmpty()) return;
        TelegramPlayer current = players.get(currentPlayerIndex);
        if (current.isVirtual() || current.getTelegramUserId() != userId) return;
        String normalized = word == null ? "" : word.trim().toLowerCase(java.util.Locale.ROOT);
        if (!validator.isValid(normalized)) {
            send("Invalid word. It must be in the dictionary, start with '"
                    + rules.getRequiredLetter(state) + "', meet the minimum length, and be unused. Try again.");
            return;
        }
        processValidWord(normalized);
    }

    private synchronized void playBotTurn() {
        if (!gameStarted || finished || players.isEmpty()) return;
        TelegramPlayer current = players.get(currentPlayerIndex);
        if (!current.isVirtual()) return;
        String word = dictionary.findUnusedWord(rules.getRequiredLetter(state), state, rules.getRequiredLength());
        if (word == null) eliminateCurrent("could not find a valid word");
        else processValidWord(word);
    }

    private void processValidWord(String word) {
        if (turnFuture != null) turnFuture.cancel(false);
        state.recordWord(word);
        if (mode != GameMode.CFL) state.updateRequiredLetter(word);
        send("Valid word: " + word);
        turnsRemainingInRound--;
        currentPlayerIndex = (currentPlayerIndex + 1) % players.size();
        startTurn();
    }

    private synchronized void eliminateCurrent(String reason) {
        if (!gameStarted || finished || players.isEmpty()) return;
        if (turnFuture != null) turnFuture.cancel(false);
        TelegramPlayer eliminated = players.remove(currentPlayerIndex);
        send(eliminated.getName() + " has been eliminated (" + reason + ").");
        turnsRemainingInRound--;
        if (players.isEmpty()) { finishGame(); return; }
        if (currentPlayerIndex >= players.size()) currentPlayerIndex = 0;
        if (players.size() == 1) { finishGame(); return; }
        startTurn();
    }

    private void finishGame() {
        if (players.size() == 1) send("🏆 Winner: " + players.get(0).getName());
        else send("Game over. No winner.");
        finish();
    }

    private void finish() {
        finished = true;
        lobbyOpen = false;
        gameStarted = false;
        if (turnFuture != null) turnFuture.cancel(false);
        if (lobbyTickerFuture != null) lobbyTickerFuture.cancel(false);
        onFinished.run();
    }

    private void send(String text) {
        try {
            client.execute(new SendMessage(String.valueOf(chatId), text));
        } catch (Exception e) {
            System.err.println("Telegram send failed: " + e.getMessage());
        }
    }
}
