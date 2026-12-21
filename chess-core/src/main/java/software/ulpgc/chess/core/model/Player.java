package software.ulpgc.chess.core.model;

import java.util.Objects;

public record Player(String id, String username) {

    public Player {
        Objects.requireNonNull(id, "Player id cannot be null");
        Objects.requireNonNull(username, "Username cannot be null");
        if (username.isBlank()) {
            throw new IllegalArgumentException("Username cannot be blank");
        }
    }

    public static Player of(String username) {
        String clean = username == null ? "" : username.trim();
        return new Player(clean.toLowerCase().replaceAll("\\s+", "-"), clean);
    }
}
