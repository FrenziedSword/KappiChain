package com.frenziedsword.telegram;

import com.frenziedsword.dictionary.Dictionary;
import com.frenziedsword.game.GameMode;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

public class TelegramGameManager {
    private final Map<Long, TelegramGameSession> sessions = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(4);
    private final TelegramClient telegramClient;
    private final Dictionary dictionary;

    public TelegramGameManager(TelegramClient telegramClient, Dictionary dictionary) {
        this.telegramClient = telegramClient;
        this.dictionary = dictionary;
    }

    public synchronized String createLobby(long chatId, GameMode mode) {
        TelegramGameSession existing = sessions.get(chatId);
        if (existing != null && !existing.isFinished()) {
            return "A lobby or game is already active in this group.";
        }
        TelegramGameSession session = new TelegramGameSession(
                chatId, mode, dictionary, telegramClient, scheduler,
                () -> sessions.remove(chatId)
        );
        sessions.put(chatId, session);
        session.openLobby();
        return "";
    }

    public TelegramGameSession getSession(long chatId) {
        return sessions.get(chatId);
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }
}
