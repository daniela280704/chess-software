package software.ulpgc.chess.backend.architecture.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Registered user account model (stores only PBKDF2 hashes and salts,
 * never plaintext passwords or recovery words).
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
        Objects.requireNonNull(username, "Username cannot be null");
        Objects.requireNonNull(passwordHash, "Password hash cannot be null");
        Objects.requireNonNull(salt, "Salt cannot be null");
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
