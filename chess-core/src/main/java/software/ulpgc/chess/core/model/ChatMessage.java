package software.ulpgc.chess.core.model;

import java.time.Instant;
import java.util.Objects;

public record ChatMessage(String id, String sender, String content, Instant sentAt) {

    public ChatMessage {
        Objects.requireNonNull(id, "Message id cannot be null");
        Objects.requireNonNull(sender, "Sender cannot be null");
        Objects.requireNonNull(content, "Content cannot be null");
        if (content.isBlank()) {
            throw new IllegalArgumentException("Message cannot be blank");
        }
        if (sentAt == null) {
            sentAt = Instant.now();
        }
    }
}
