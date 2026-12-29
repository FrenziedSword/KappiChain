
package com.frenziedsword.telegram;

import com.frenziedsword.telegram.KappiWordChain;
import io.javalin.Javalin;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.meta.api.methods.updates.SetWebhook;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class TelegramMain {

    private static final String WEBHOOK_PATH = "/kappi";

    public static void main(String[] args) throws IOException {

        String botToken = requireEnv("Kappi_Wordchain");
        String webhookURL = requireEnv("Kappi_Webhook_URL");
        String webhookSecret = requireEnv("Kappi_Webhook_Secret");

        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));

        if (!webhookURL.endsWith(WEBHOOK_PATH)) {
            throw new IllegalArgumentException("Kappi Webhook URL must ends with " + WEBHOOK_PATH);
        }

        TelegramClient telegramClient = new OkHttpTelegramClient(botToken);
        KappiWordChain bot = new KappiWordChain(botToken);
        ObjectMapper objectMapper = new ObjectMapper();
        Javalin app = Javalin.create();

        app.post(WEBHOOK_PATH, ctx -> {
            String receivedSecret = ctx.header("X-Telegram-Bot-Api-Secret-Token");

            if (receivedSecret == null || !MessageDigest.isEqual(
                    receivedSecret.getBytes(StandardCharsets.UTF_8),
                    webhookSecret.getBytes(StandardCharsets.UTF_8)
            )) {
                ctx.status(401);
                ctx.result("Unauthorized");
                return;
            }

            try {
                Update update = objectMapper.readValue(ctx.body(), Update.class);
                bot.processUpdate(update);
                ctx.status(200);
                ctx.result("OK");
            } catch (Exception e) {
                e.printStackTrace();

                //Non-2xx tells Telegram that delivery failed.
                ctx.status(500);
                ctx.result("Update processing failed");
            }
        });

        app.start(port);

        try {
            SetWebhook setWebhook = SetWebhook.builder()
                    .url(webhookURL)
                    .secretToken(webhookSecret)
                    .build();
            telegramClient.execute(setWebhook);

            IO.println("Kappi Wordchain webhook registered.");
            IO.println("Listening on port: " + port);
            IO.println("Webhook path: " + WEBHOOK_PATH);
        } catch (TelegramApiException e) {
            app.stop();
            throw new RuntimeException("Failer to register Telegram webhook.", e);
        }
    }

    private static String requireEnv(String name) {
        String value = System.getenv(name);
        if(value == null || value.isBlank()) {
            throw new IllegalStateException("Missing environment variable: " + name);
        }
        return value;
    }
}
