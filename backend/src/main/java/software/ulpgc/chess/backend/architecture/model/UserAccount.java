package software.ulpgc.chess.backend.architecture.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Modelo de cuenta de usuario registrada (solo almacena hashes PBKDF2 y salts,
 * nunca contraseñas ni palabras de recuperación en claro).
 */
public record UserAccount(
        String username,
        String passwordHash,
        String salt,
        String recoveryHash,
        String recoverySalt,
        Instant createdAt
) {
    public UserAccount(String username, String passwordHash, String salt, Instant createdAt) {
        this(username, passwordHash, salt, null, null, createdAt);
    }

    public UserAccount {
        Objects.requireNonNull(username, "El nombre de usuario no puede ser nulo");
        Objects.requireNonNull(passwordHash, "El hash de contraseña no puede ser nulo");
        Objects.requireNonNull(salt, "El salt no puede ser nulo");
        createdAt = createdAt == null ? Instant.now() : createdAt;
    }

    public boolean hasRecoveryConfigured() {
        return recoveryHash != null && !recoveryHash.isBlank()
                && recoverySalt != null && !recoverySalt.isBlank();
    }

    public UserAccount withNewPassword(String newPasswordHash, String newSalt) {
        return new UserAccount(username, newPasswordHash, newSalt, recoveryHash, recoverySalt, createdAt);
    }
}
