package com.frenziedsword.telegram;

public class TelegramPlayer {
    private final Long telegramUserId;
    private final String name;
    private final boolean virtual;

    public TelegramPlayer(Long telegramUserId, String name, boolean virtual) {
        this.telegramUserId = telegramUserId;
        this.name = name;
        this.virtual = virtual;
    }

    public Long getTelegramUserId() { return telegramUserId; }
    public String getName() { return name; }
    public boolean isVirtual() { return virtual; }
}
