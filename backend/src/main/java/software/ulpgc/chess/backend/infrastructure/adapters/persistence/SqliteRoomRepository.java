package software.ulpgc.chess.backend.infrastructure.adapters.persistence;

import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.core.model.ChatMessage;
import software.ulpgc.chess.core.model.Game;
import software.ulpgc.chess.core.model.GameStatus;
import software.ulpgc.chess.core.model.Move;
import software.ulpgc.chess.core.model.Player;
import software.ulpgc.chess.core.model.Room;
import software.ulpgc.chess.core.model.board.Piece;
import software.ulpgc.chess.core.model.board.Square;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Adaptador de salida relacional sobre SQLite JDBC.
 * Persiste salas, jugadores, espectadores, movimientos, relojes, ofertas de tablas
 * y mensajes de chat en tablas normalizadas.
 */
public class SqliteRoomRepository implements RoomRepository {

    private final String jdbcUrl;

    public SqliteRoomRepository(Path databaseFile) {
        try {
            if (databaseFile.getParent() != null) {
                Files.createDirectories(databaseFile.getParent());
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo crear el directorio de base de datos", e);
        }
        this.jdbcUrl = "jdbc:sqlite:" + databaseFile.toAbsolutePath();
        initializeSchema();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(jdbcUrl);
    }

    private void initializeSchema() {
        try (Connection conn = connect(); Statement st = conn.createStatement()) {
            st.execute("""
                    CREATE TABLE IF NOT EXISTS rooms (
                        id TEXT PRIMARY KEY,
                        code TEXT NOT NULL UNIQUE,
                        name TEXT NOT NULL,
                        white_player TEXT NOT NULL,
                        black_player TEXT,
                        status TEXT NOT NULL,
                        winner TEXT,
                        result_reason TEXT,
                        draw_offered_by TEXT,
                        initial_time_sec INTEGER NOT NULL DEFAULT 600,
                        increment_sec INTEGER NOT NULL DEFAULT 0,
                        white_time_ms INTEGER NOT NULL DEFAULT 600000,
                        black_time_ms INTEGER NOT NULL DEFAULT 600000,
                        last_turn_at TEXT,
                        created_at TEXT NOT NULL,
                        updated_at TEXT NOT NULL
                    )
                    """);
            migrateColumnIfMissing(st, "ALTER TABLE rooms ADD COLUMN result_reason TEXT");
            migrateColumnIfMissing(st, "ALTER TABLE rooms ADD COLUMN draw_offered_by TEXT");
            migrateColumnIfMissing(st, "ALTER TABLE rooms ADD COLUMN initial_time_sec INTEGER NOT NULL DEFAULT 600");
            migrateColumnIfMissing(st, "ALTER TABLE rooms ADD COLUMN increment_sec INTEGER NOT NULL DEFAULT 0");
            migrateColumnIfMissing(st, "ALTER TABLE rooms ADD COLUMN white_time_ms INTEGER NOT NULL DEFAULT 600000");
            migrateColumnIfMissing(st, "ALTER TABLE rooms ADD COLUMN black_time_ms INTEGER NOT NULL DEFAULT 600000");
            migrateColumnIfMissing(st, "ALTER TABLE rooms ADD COLUMN last_turn_at TEXT");

            st.execute("""
                    CREATE TABLE IF NOT EXISTS moves (
                        room_id TEXT NOT NULL,
                        ply INTEGER NOT NULL,
                        from_sq TEXT NOT NULL,
                        to_sq TEXT NOT NULL,
                        promotion TEXT,
                        player TEXT,
                        notation TEXT NOT NULL,
                        played_at TEXT NOT NULL,
                        PRIMARY KEY (room_id, ply),
                        FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE CASCADE
                    )
                    """);
            st.execute("""
                    CREATE TABLE IF NOT EXISTS spectators (
                        room_id TEXT NOT NULL,
                        username TEXT NOT NULL,
                        PRIMARY KEY (room_id, username),
                        FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE CASCADE
                    )
                    """);
            st.execute("""
                    CREATE TABLE IF NOT EXISTS chat_messages (
                        id TEXT PRIMARY KEY,
                        room_id TEXT NOT NULL,
                        sender TEXT NOT NULL,
                        content TEXT NOT NULL,
                        sent_at TEXT NOT NULL,
                        FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE CASCADE
                    )
                    """);
        } catch (SQLException e) {
            throw new RuntimeException("Error inicializando esquema SQLite", e);
        }
    }

    private void migrateColumnIfMissing(Statement st, String ddl) {
        try {
            st.execute(ddl);
        } catch (SQLException ignored) {
            // La columna ya existe en la tabla
        }
    }

    @Override
    public synchronized void save(Room room) {
        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement("""
                        INSERT INTO rooms (
                            id, code, name, white_player, black_player, status, winner,
                            result_reason, draw_offered_by, initial_time_sec, increment_sec,
                            white_time_ms, black_time_ms, last_turn_at, created_at, updated_at
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        ON CONFLICT(id) DO UPDATE SET
                            code = excluded.code,
                            name = excluded.name,
                            white_player = excluded.white_player,
                            black_player = excluded.black_player,
                            status = excluded.status,
                            winner = excluded.winner,
                            result_reason = excluded.result_reason,
                            draw_offered_by = excluded.draw_offered_by,
                            initial_time_sec = excluded.initial_time_sec,
                            increment_sec = excluded.increment_sec,
                            white_time_ms = excluded.white_time_ms,
                            black_time_ms = excluded.black_time_ms,
                            last_turn_at = excluded.last_turn_at,
                            updated_at = excluded.updated_at
                        """)) {
                    Game game = room.game();
                    ps.setString(1, room.id());
                    ps.setString(2, room.code());
                    ps.setString(3, room.name());
                    ps.setString(4, room.whitePlayer().username());
                    ps.setString(5, room.blackPlayer().map(Player::username).orElse(null));
                    ps.setString(6, game.status().name());
                    ps.setString(7, game.winner());
                    ps.setString(8, game.resultReason());
                    ps.setString(9, game.drawOfferedBy());
                    ps.setLong(10, game.initialTimeSeconds());
                    ps.setLong(11, game.incrementSeconds());
                    ps.setLong(12, game.whiteTimeMillis());
                    ps.setLong(13, game.blackTimeMillis());
                    ps.setString(14, game.lastTurnStartedAt() != null ? game.lastTurnStartedAt().toString() : null);
                    ps.setString(15, room.createdAt().toString());
                    ps.setString(16, room.updatedAt().toString());
                    ps.executeUpdate();
                }

                // Sync moves
                try (PreparedStatement del = conn.prepareStatement("DELETE FROM moves WHERE room_id = ?")) {
                    del.setString(1, room.id());
                    del.executeUpdate();
                }
                List<Move> moves = room.game().moves();
                if (!moves.isEmpty()) {
                    try (PreparedStatement ins = conn.prepareStatement("""
                            INSERT INTO moves (room_id, ply, from_sq, to_sq, promotion, player, notation, played_at)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                            """)) {
                        for (int i = 0; i < moves.size(); i++) {
                            Move m = moves.get(i);
                            ins.setString(1, room.id());
                            ins.setInt(2, i + 1);
                            ins.setString(3, m.from().value());
                            ins.setString(4, m.to().value());
                            ins.setString(5, m.promotion() != null ? String.valueOf(m.promotion().symbol()) : null);
                            ins.setString(6, m.player());
                            ins.setString(7, m.notation());
                            ins.setString(8, m.playedAt().toString());
                            ins.addBatch();
                        }
                        ins.executeBatch();
                    }
                }

                // Sync spectators
                try (PreparedStatement del = conn.prepareStatement("DELETE FROM spectators WHERE room_id = ?")) {
                    del.setString(1, room.id());
                    del.executeUpdate();
                }
                if (!room.spectators().isEmpty()) {
                    try (PreparedStatement ins = conn.prepareStatement(
                            "INSERT OR IGNORE INTO spectators (room_id, username) VALUES (?, ?)")) {
                        for (Player sp : room.spectators()) {
                            ins.setString(1, room.id());
                            ins.setString(2, sp.username());
                            ins.addBatch();
                        }
                        ins.executeBatch();
                    }
                }

                // Sync chat messages
                if (!room.chatMessages().isEmpty()) {
                    try (PreparedStatement ins = conn.prepareStatement("""
                            INSERT OR IGNORE INTO chat_messages (id, room_id, sender, content, sent_at)
                            VALUES (?, ?, ?, ?, ?)
                            """)) {
                        for (ChatMessage msg : room.chatMessages()) {
                            ins.setString(1, msg.id());
                            ins.setString(2, room.id());
                            ins.setString(3, msg.sender());
                            ins.setString(4, msg.content());
                            ins.setString(5, msg.sentAt().toString());
                            ins.addBatch();
                        }
                        ins.executeBatch();
                    }
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error guardando la sala en SQLite", e);
        }
    }

    @Override
    public synchronized Optional<Room> findById(String id) {
        if (id == null || id.isBlank()) return Optional.empty();
        return querySingle("SELECT * FROM rooms WHERE id = ?", id);
    }

    @Override
    public synchronized Optional<Room> findByCode(String code) {
        if (code == null || code.isBlank()) return Optional.empty();
        return querySingle("SELECT * FROM rooms WHERE UPPER(code) = UPPER(?)", code.trim());
    }

    @Override
    public synchronized List<Room> findAll() {
        List<Room> rooms = new ArrayList<>();
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM rooms ORDER BY updated_at DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rooms.add(hydrateRoom(conn, rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error listando salas en SQLite", e);
        }
        return rooms;
    }

    private Optional<Room> querySingle(String sql, String param) {
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(hydrateRoom(conn, rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error consultando sala en SQLite", e);
        }
        return Optional.empty();
    }

    private Room hydrateRoom(Connection conn, ResultSet rs) throws SQLException {
        String roomId = rs.getString("id");
        String code = rs.getString("code");
        String name = rs.getString("name");
        String white = rs.getString("white_player");
        String black = rs.getString("black_player");
        GameStatus status = GameStatus.valueOf(rs.getString("status"));
        String winner = rs.getString("winner");
        String resultReason = rs.getString("result_reason");
        String drawOfferedBy = rs.getString("draw_offered_by");
        long initialTimeSec = rs.getLong("initial_time_sec");
        long incrementSec = rs.getLong("increment_sec");
        long whiteTimeMs = rs.getLong("white_time_ms");
        long blackTimeMs = rs.getLong("black_time_ms");
        String lastTurnRaw = rs.getString("last_turn_at");
        Instant lastTurnAt = (lastTurnRaw != null && !lastTurnRaw.isBlank()) ? Instant.parse(lastTurnRaw) : null;
        Instant createdAt = Instant.parse(rs.getString("created_at"));
        Instant updatedAt = Instant.parse(rs.getString("updated_at"));

        List<Move> moves = loadMoves(conn, roomId);
        List<Player> spectators = loadSpectators(conn, roomId);
        List<ChatMessage> chats = loadChats(conn, roomId);

        Game game = new Game(
                moves, status, winner, resultReason, drawOfferedBy,
                initialTimeSec, incrementSec, whiteTimeMs, blackTimeMs, lastTurnAt
        );
        return new Room(
                roomId,
                code,
                name,
                Player.of(white),
                black != null ? Player.of(black) : null,
                spectators,
                game,
                chats,
                createdAt,
                updatedAt
        );
    }

    private List<Move> loadMoves(Connection conn, String roomId) throws SQLException {
        List<Move> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT * FROM moves WHERE room_id = ? ORDER BY ply ASC")) {
            ps.setString(1, roomId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String promo = rs.getString("promotion");
                    list.add(new Move(
                            Square.of(rs.getString("from_sq")),
                            Square.of(rs.getString("to_sq")),
                            promo != null && !promo.isEmpty() ? Piece.of(promo.charAt(0)) : null,
                            rs.getString("player"),
                            rs.getString("notation"),
                            Instant.parse(rs.getString("played_at"))
                    ));
                }
            }
        }
        return list;
    }

    private List<Player> loadSpectators(Connection conn, String roomId) throws SQLException {
        List<Player> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT username FROM spectators WHERE room_id = ?")) {
            ps.setString(1, roomId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(Player.of(rs.getString("username")));
                }
            }
        }
        return list;
    }

    private List<ChatMessage> loadChats(Connection conn, String roomId) throws SQLException {
        List<ChatMessage> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT * FROM chat_messages WHERE room_id = ? ORDER BY sent_at ASC")) {
            ps.setString(1, roomId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new ChatMessage(
                            rs.getString("id"),
                            rs.getString("sender"),
                            rs.getString("content"),
                            Instant.parse(rs.getString("sent_at"))
                    ));
                }
            }
        }
        return list;
    }
}
