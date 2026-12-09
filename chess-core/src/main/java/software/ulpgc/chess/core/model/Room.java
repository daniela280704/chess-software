package software.ulpgc.chess.core.model;

import software.ulpgc.chess.core.model.board.Color;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class Room {

    private final String id;
    private final String code;
    private final String name;
    private final Player whitePlayer;
    private Player blackPlayer;
    private final List<Player> spectators;
    private final Game game;
    private final List<ChatMessage> chatMessages;
    private final Instant createdAt;
    private Instant updatedAt;

    public Room(
            String id,
            String code,
            String name,
            Player whitePlayer,
            Player blackPlayer,
            List<Player> spectators,
            Game game,
            List<ChatMessage> chatMessages,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "El id de sala no puede ser nulo");
        this.code = Objects.requireNonNull(code, "El código de sala no puede ser nulo");
        this.name = Objects.requireNonNull(name, "El nombre de sala no puede ser nulo");
        this.whitePlayer = Objects.requireNonNull(whitePlayer, "El jugador de blancas no puede ser nulo");
        this.blackPlayer = blackPlayer;
        this.spectators = new ArrayList<>(spectators == null ? List.of() : spectators);
        this.game = game == null ? new Game() : game;
        this.chatMessages = new ArrayList<>(chatMessages == null ? List.of() : chatMessages);
        this.createdAt = createdAt == null ? Instant.now() : createdAt;
        this.updatedAt = updatedAt == null ? this.createdAt : updatedAt;
    }

    public static Room create(String id, String code, String name, Player creator) {
        return create(id, code, name, creator, Game.DEFAULT_INITIAL_TIME_SECONDS, Game.DEFAULT_INCREMENT_SECONDS);
    }

    public static Room create(
            String id,
            String code,
            String name,
            Player creator,
            long initialTimeSeconds,
            long incrementSeconds
    ) {
        Instant now = Instant.now();
        return new Room(id, code, name, creator, null, List.of(),
                new Game(initialTimeSeconds, incrementSeconds), List.of(), now, now);
    }

    public String id() {
        return id;
    }

    public String code() {
        return code;
    }

    public String name() {
        return name;
    }

    public Player whitePlayer() {
        return whitePlayer;
    }

    public Optional<Player> blackPlayer() {
        return Optional.ofNullable(blackPlayer);
    }

    public List<Player> spectators() {
        return Collections.unmodifiableList(spectators);
    }

    public Game game() {
        return game;
    }

    public List<ChatMessage> chatMessages() {
        return Collections.unmodifiableList(chatMessages);
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    public void touch() {
        this.updatedAt = Instant.now();
    }

    public boolean isFull() {
        return blackPlayer != null;
    }

    public void assignBlackPlayer(Player player) {
        this.blackPlayer = Objects.requireNonNull(player);
        if (game.status() == GameStatus.WAITING) {
            game.setStatus(GameStatus.IN_PROGRESS);
            game.startClockIfNeeded(Instant.now());
        }
        touch();
    }

    public void addSpectator(Player spectator) {
        boolean exists = spectators.stream()
                .anyMatch(p -> p.username().equalsIgnoreCase(spectator.username()));
        if (!exists) {
            spectators.add(spectator);
            touch();
        }
    }

    public void addChatMessage(ChatMessage message) {
        chatMessages.add(Objects.requireNonNull(message));
        touch();
    }

    public Optional<Color> colorOf(String username) {
        if (username == null) return Optional.empty();
        if (whitePlayer.username().equalsIgnoreCase(username)) return Optional.of(Color.White);
        if (blackPlayer != null && blackPlayer.username().equalsIgnoreCase(username)) return Optional.of(Color.Black);
        return Optional.empty();
    }

    public Optional<Player> playerOf(Color color) {
        return color == Color.White ? Optional.of(whitePlayer) : Optional.ofNullable(blackPlayer);
    }
}
