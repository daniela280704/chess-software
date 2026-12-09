package software.ulpgc.chess.backend.infrastructure.adapters.serialization;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import software.ulpgc.chess.backend.architecture.ports.RoomSerializer;
import software.ulpgc.chess.core.model.ChatMessage;
import software.ulpgc.chess.core.model.Game;
import software.ulpgc.chess.core.model.GameStatus;
import software.ulpgc.chess.core.model.Move;
import software.ulpgc.chess.core.model.Player;
import software.ulpgc.chess.core.model.Room;
import software.ulpgc.chess.core.model.board.Piece;
import software.ulpgc.chess.core.model.board.Square;

import java.time.Instant;
import java.util.List;

/**
 * Adaptador Gson que implementa el puerto {@link RoomSerializer} para persistencia en ficheros.
 */
public class GsonRoomSerializer implements RoomSerializer {

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    private record PersistedMove(String from, String to, String promotion, String player, String notation, String playedAt) {}
    private record PersistedChat(String id, String sender, String content, String sentAt) {}
    private record PersistedRoom(
            String id,
            String code,
            String name,
            String whitePlayer,
            String blackPlayer,
            List<String> spectators,
            String status,
            String winner,
            String resultReason,
            String drawOfferedBy,
            Long initialTimeSeconds,
            Long incrementSeconds,
            Long whiteTimeMillis,
            Long blackTimeMillis,
            String lastTurnStartedAt,
            List<PersistedMove> moves,
            List<PersistedChat> chat,
            String createdAt,
            String updatedAt
    ) {}

    @Override
    public String serialize(Room room) {
        Game game = room.game();
        PersistedRoom snapshot = new PersistedRoom(
                room.id(),
                room.code(),
                room.name(),
                room.whitePlayer().username(),
                room.blackPlayer().map(Player::username).orElse(null),
                room.spectators().stream().map(Player::username).toList(),
                game.status().name(),
                game.winner(),
                game.resultReason(),
                game.drawOfferedBy(),
                game.initialTimeSeconds(),
                game.incrementSeconds(),
                game.whiteTimeMillis(),
                game.blackTimeMillis(),
                game.lastTurnStartedAt() != null ? game.lastTurnStartedAt().toString() : null,
                game.moves().stream()
                        .map(m -> new PersistedMove(
                                m.from().value(),
                                m.to().value(),
                                m.promotion() != null ? String.valueOf(m.promotion().symbol()) : null,
                                m.player(),
                                m.notation(),
                                m.playedAt().toString()
                        )).toList(),
                room.chatMessages().stream()
                        .map(c -> new PersistedChat(c.id(), c.sender(), c.content(), c.sentAt().toString()))
                        .toList(),
                room.createdAt().toString(),
                room.updatedAt().toString()
        );
        return gson.toJson(snapshot);
    }

    @Override
    public Room deserialize(String data) {
        PersistedRoom snapshot = gson.fromJson(data, PersistedRoom.class);
        List<Move> moves = snapshot.moves() == null ? List.of() : snapshot.moves().stream()
                .map(pm -> new Move(
                        Square.of(pm.from()),
                        Square.of(pm.to()),
                        pm.promotion() != null && !pm.promotion().isEmpty() ? Piece.of(pm.promotion().charAt(0)) : null,
                        pm.player(),
                        pm.notation(),
                        pm.playedAt() != null ? Instant.parse(pm.playedAt()) : Instant.now()
                )).toList();

        List<ChatMessage> chats = snapshot.chat() == null ? List.of() : snapshot.chat().stream()
                .map(pc -> new ChatMessage(
                        pc.id(),
                        pc.sender(),
                        pc.content(),
                        pc.sentAt() != null ? Instant.parse(pc.sentAt()) : Instant.now()
                )).toList();

        List<Player> spectators = snapshot.spectators() == null ? List.of() : snapshot.spectators().stream()
                .map(Player::of)
                .toList();

        long initialTime = snapshot.initialTimeSeconds() != null
                ? snapshot.initialTimeSeconds()
                : Game.DEFAULT_INITIAL_TIME_SECONDS;
        long increment = snapshot.incrementSeconds() != null ? snapshot.incrementSeconds() : 0L;
        long whiteMs = snapshot.whiteTimeMillis() != null ? snapshot.whiteTimeMillis() : initialTime * 1000L;
        long blackMs = snapshot.blackTimeMillis() != null ? snapshot.blackTimeMillis() : initialTime * 1000L;
        Instant lastTurn = (snapshot.lastTurnStartedAt() != null && !snapshot.lastTurnStartedAt().isBlank())
                ? Instant.parse(snapshot.lastTurnStartedAt())
                : null;

        Game game = new Game(
                moves,
                GameStatus.valueOf(snapshot.status()),
                snapshot.winner(),
                snapshot.resultReason(),
                snapshot.drawOfferedBy(),
                initialTime,
                increment,
                whiteMs,
                blackMs,
                lastTurn
        );
        return new Room(
                snapshot.id(),
                snapshot.code(),
                snapshot.name(),
                Player.of(snapshot.whitePlayer()),
                snapshot.blackPlayer() != null ? Player.of(snapshot.blackPlayer()) : null,
                spectators,
                game,
                chats,
                Instant.parse(snapshot.createdAt()),
                Instant.parse(snapshot.updatedAt())
        );
    }
}
