package software.ulpgc.chess.core.model;

import java.util.Objects;

public record Player(String id, String username) {

    public Player {
        Objects.requireNonNull(id, "El id de jugador no puede ser nulo");
        Objects.requireNonNull(username, "El nombre de usuario no puede ser nulo");
        if (username.isBlank()) {
            throw new IllegalArgumentException("El nombre de usuario no puede estar vacío");
        }
    }

    public static Player of(String username) {
        String clean = username == null ? "" : username.trim();
        return new Player(clean.toLowerCase().replaceAll("\\s+", "-"), clean);
    }
}
