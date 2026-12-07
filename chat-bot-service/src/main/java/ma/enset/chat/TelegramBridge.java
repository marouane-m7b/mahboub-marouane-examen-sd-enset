package ma.enset.chat;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Component
class TelegramBridge {
    private static final Logger LOG = LoggerFactory.getLogger(TelegramBridge.class);
    private final ChatController chat;
    private final RestClient telegram;
    private final String token;
    private final long allowedChatId;
    private final long startedAt = Instant.now().getEpochSecond();
    private long offset;

    TelegramBridge(ChatController chat, @Value("${telegram.bot.token}") String token,
                   @Value("${telegram.allowed-chat-id}") long allowedChatId) {
        this.chat = chat;
        this.token = token;
        this.allowedChatId = allowedChatId;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(4));
        factory.setReadTimeout(Duration.ofSeconds(15));
        telegram = RestClient.builder().baseUrl("https://api.telegram.org")
            .requestFactory(factory).build();
    }

    @Scheduled(fixedDelay = 2000)
    void poll() {
        if (token.isBlank() || allowedChatId == 0) {
            return;
        }

        try {
            JsonNode updates = call("getUpdates", Map.of("offset", offset, "timeout", 8,
                "allowed_updates", List.of("message")));
            for (JsonNode update : updates) {
                replyTo(update.path("message"));
                offset = update.path("update_id").asLong() + 1;
            }
        } catch (RestClientResponseException ex) {
            LOG.warn("Telegram API returned HTTP {}", ex.getStatusCode().value());
        } catch (RuntimeException ex) {
            LOG.warn("Telegram polling failed ({})", ex.getClass().getSimpleName());
        }
    }

    private void replyTo(JsonNode message) {
        var target = message.path("chat");
        if (message.path("date").asLong() < startedAt || !"private".equals(target.path("type").asText()) || target.path("id").asLong() != allowedChatId
                || !message.path("text").isTextual()) {
            return;
        }
        String answer;
        try {
            answer = chat.chat(new ChatController.Message(message.path("text").asText())).answer();
        } catch (ResponseStatusException ex) {
            answer = ex.getReason();
        }
        if (answer.length() > 4000) {
            int end = answer.offsetByCodePoints(0, Math.min(2000, answer.codePointCount(0, answer.length())));
            answer = answer.substring(0, end) + "…";
        }
        call("sendMessage", Map.of("chat_id", allowedChatId, "text", answer));
    }

    private JsonNode call(String method, Map<String, ?> body) {
        JsonNode response = telegram.post().uri("/bot{token}/{method}", token, method)
            .contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(JsonNode.class);
        if (response == null || !response.path("ok").asBoolean()) {
            throw new IllegalStateException("Telegram request failed");
        }
        return response.path("result");
    }
}
