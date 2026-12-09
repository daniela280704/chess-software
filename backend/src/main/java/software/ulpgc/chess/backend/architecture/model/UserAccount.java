package software.ulpgc.chess.backend.architecture.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Modelo de cuenta de usuario registrada (solo almacena hash y salt, nunca contraseñas en claro).
 */
public record UserAccount(String username, String passwordHash, String salt, Instant createdAt) {
    public UserAccount {
        Objects.requireNonNull(username, "El nombre de usuario no puede ser nulo");
        Objects.requireNonNull(passwordHash, "El hash de contraseña no puede ser nulo");
        Objects.requireNonNull(salt, "El salt no puede ser nulo");
        createdAt = createdAt == null ? Instant.now() : createdAt;
    }
}
