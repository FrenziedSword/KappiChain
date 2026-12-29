
package com.frenziedsword.telegram;

import com.frenziedsword.dictionary.Dictionary;
import com.frenziedsword.game.GameMode;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.meta.api.methods.groupadministration.GetChatMember;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.chatmember.ChatMember;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.io.IOException;

public class KappiWordChain {
    private final TelegramClient telegramClient;
    private final TelegramGameManager gameManager;
    public KappiWordChain(String botToken) throws IOException {
        this.telegramClient = new OkHttpTelegramClient(botToken);
        gameManager = new TelegramGameManager(telegramClient, new Dictionary());
    }
    public void processUpdate(Update update) {
        if (update == null || !update.hasMessage()) return;
        var msg = update.getMessage();
        if (!msg.hasText()) return;
        String name = msg.getFrom().getFirstName();
        if (msg.getFrom().getLastName() != null) name += " " + msg.getFrom().getLastName();
        long chatId = msg.getChatId();
        long userId = msg.getFrom().getId();
        String text = msg.getText().trim();
        String[] parts = text.split("\\s", 2);
        String command = parts[0].split("@", 2)[0].toLowerCase();
        String argument = parts.length > 1 ? parts[1].trim() : "";
        if (text.isEmpty()) return;
        // Process command
        try {
            String response = switch (command) {
                case "/start" -> "Welcome to Kappi WordChain! Use /help to see the commands.";
                case "/ping" -> "Pong!";
                case "/help" -> helpText();
                case "/startclassic" -> createLobby(chatId, GameMode.CLASSIC);
                case "/starthard" -> createLobby(chatId, GameMode.HARD);
                case "/startcfl" -> createLobby(chatId, GameMode.CFL);
                case "/join" -> join(chatId, userId, name);
                case "/joinbot" -> joinBot(chatId);
                case "/players" -> players(chatId);
                case "/leave" -> leave(chatId, userId);
                case "/extend" -> extend(chatId, userId, argument);
                case "/forcestart" -> forceStart(chatId, userId);
                default -> null;
            };
            if (response != null && !response.isBlank()) send(chatId, response);
            else if (!command.startsWith("/")) {
                TelegramGameSession session = gameManager.getSession(chatId);
                if (session != null) session.acceptWord(userId, text);
            }
        } catch (Exception e) {
            send(chatId, "Something went wrong while processing that command. Please try again.");
            System.err.println("Command error: " + e.getMessage());
        }
    }

    private String createLobby(long chatId, GameMode mode) {
        if (!isGroup(chatId)) return "This game is designed for group chats. Add the bot to a group first.";
        return gameManager.createLobby(chatId, mode);
    }

    private String join(long chatId, long userId, String name) {
        TelegramGameSession session = gameManager.getSession(chatId);
        return session == null ? "There is no active lobby. Start one with /startclassic, /starthard, or /startcfl."
                : session.join(userId, name);
    }

    private String joinBot(long chatId) {
        TelegramGameSession session = gameManager.getSession(chatId);
        return session == null ? "There is no active lobby." : session.joinBot();
    }

    private String players(long chatId) {
        TelegramGameSession session = gameManager.getSession(chatId);
        return session == null ? "There is no active lobby or game." : session.playersList();
    }

    private String leave(long chatId, long userId) {
        TelegramGameSession session = gameManager.getSession(chatId);
        return session == null ? "There is no active lobby." : session.leave(userId);
    }

    private String extend(long chatId, long userId, String argument) throws TelegramApiException {
        TelegramGameSession session = gameManager.getSession(chatId);
        if (session == null) return "There is no active lobby.";
        int seconds;
        try {
            seconds = argument.isBlank() ? 60 : Integer.parseInt(argument);
        } catch (NumberFormatException e) {
            return "Usage: /extend [seconds]. Example: /extend 60";
        }
        return session.extend(userId, isAdmin(chatId, userId), seconds);
    }

    private String forceStart(long chatId, long userId) throws TelegramApiException {
        TelegramGameSession session = gameManager.getSession(chatId);
        if (session == null) return "There is no active lobby.";
        if (!isAdmin(chatId, userId)) return "Only group admins can use /forcestart.";
        return session.forceStart();
    }

    private boolean isAdmin(long chatId, long userId) throws TelegramApiException {
        ChatMember member = telegramClient.execute(
                GetChatMember.builder().chatId(chatId).userId(userId).build());
        return "creator".equals(member.getStatus()) || "administrator".equals(member.getStatus());
    }

    private boolean isGroup(long chatId) {
        // Telegram group and supergroup chat IDs are negative.
        return chatId < 0;
    }

    private String helpText() {
        return "KAPPI WORDCHAIN COMMANDS\n\n"
                + "/startclassic - Create a Classic lobby\n"
                + "/starthard - Create a Hard lobby\n"
                + "/startcfl - Create a CFL lobby\n"
                + "/join - Join the open lobby\n"
                + "/joinbot - Add the virtual player\n"
                + "/players - Show lobby players\n"
                + "/leave - Leave the open lobby\n"
                + "/extend [seconds] - Extend the lobby (max 120 seconds per use)\n"
                + "/forcestart - Admins: start immediately\n\n"
                + "The lobby opens for 60 seconds and starts automatically. "
                + "Each regular member can extend once; admins can extend repeatedly. "
                + "The shared extension limit is 300 seconds.";
    }

    private void send(long chatId, String text) {
        try {
            telegramClient.execute(new SendMessage(String.valueOf(chatId), text));
        } catch (TelegramApiException e) {
            System.err.println("Error sending message: " + e.getMessage());
        }
    }
}
