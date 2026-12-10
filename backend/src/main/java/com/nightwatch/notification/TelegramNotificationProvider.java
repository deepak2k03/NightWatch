package com.nightwatch.notification;

import com.nightwatch.config.NightWatchProperties;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;

@Component
public class TelegramNotificationProvider implements NotificationProvider {

    private final NightWatchProperties properties;
    private final RestClient restClient;

    public TelegramNotificationProvider(NightWatchProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory rf = new SimpleClientHttpRequestFactory();
        rf.setConnectTimeout(Duration.ofSeconds(5));
        rf.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder()
                .baseUrl("https://api.telegram.org")
                .requestFactory(rf)
                .build();
    }

    @Override
    public String channelName() {
        return "telegram";
    }

    @Override
    public boolean isConfigured() {
        String token = properties.getNotifications().getTelegramBotToken();
        return token != null && !token.isBlank();
    }

    @Override
    public DeliveryResult send(NotificationMessage message) {
        if (!isConfigured()) {
            return new DeliveryResult(false, true, "FAILED", null, "Telegram bot token not configured");
        }
        String chatId = (message.recipientTelegramChatId() != null && !message.recipientTelegramChatId().isBlank())
                ? message.recipientTelegramChatId()
                : properties.getNotifications().getTelegramDefaultChatId();
        if (chatId == null || chatId.isBlank()) {
            return new DeliveryResult(false, true, "FAILED", null, "No Telegram chat_id available");
        }

        try {
            String text = NotificationFormatter.formatPlainText(message);
            Map<?, ?> response = restClient.post()
                    .uri("/bot" + properties.getNotifications().getTelegramBotToken() + "/sendMessage")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("chat_id", chatId, "text", text))
                    .retrieve()
                    .body(Map.class);

            if (response != null && Boolean.TRUE.equals(response.get("ok"))) {
                Object result = response.get("result");
                String msgId = result instanceof Map<?, ?> m && m.get("message_id") != null
                        ? String.valueOf(m.get("message_id"))
                        : "tg-accepted";
                return new DeliveryResult(true, true, "DELIVERED", msgId, null);
            }
            return new DeliveryResult(false, true, "FAILED", null, "Telegram API did not confirm acceptance");
        } catch (Exception ex) {
            return new DeliveryResult(false, true, "FAILED", null, ex.getMessage());
        }
    }
}
