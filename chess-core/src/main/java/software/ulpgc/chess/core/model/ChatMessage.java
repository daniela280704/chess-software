package software.ulpgc.chess.core.model;

import java.time.Instant;
import java.util.Objects;

public record ChatMessage(String id, String sender, String content, Instant sentAt) {

    public ChatMessage {
        Objects.requireNonNull(id, "El id de mensaje no puede ser nulo");
        Objects.requireNonNull(sender, "El remitente no puede ser nulo");
        Objects.requireNonNull(content, "El contenido no puede ser nulo");
        if (content.isBlank()) {
            throw new IllegalArgumentException("El mensaje no puede estar vacío");
        }
        if (sentAt == null) {
            sentAt = Instant.now();
        }
    }
}
