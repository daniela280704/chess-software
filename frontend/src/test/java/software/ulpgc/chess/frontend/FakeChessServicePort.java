package software.ulpgc.chess.frontend;

import software.ulpgc.chess.core.domain.DrawDetector;
import software.ulpgc.chess.core.domain.MaterialEvaluator;
import software.ulpgc.chess.core.domain.MoveValidator;
import software.ulpgc.chess.core.domain.ValidationResult;
import software.ulpgc.chess.core.model.*;
import software.ulpgc.chess.core.model.board.Color;
import software.ulpgc.chess.core.model.board.Piece;
import software.ulpgc.chess.core.model.board.Square;
import software.ulpgc.chess.frontend.architecture.model.FrontendModels.*;
import software.ulpgc.chess.frontend.architecture.ports.ChessServicePort;

import java.time.Instant;
import java.util.*;

/**
 * Doble de prueba (Fake) del puerto {@link ChessServicePort} del frontend.
 * Demuestra que el adaptador HTTP puede sustituirse sin modificar el controlador
 * ni los casos de uso de interacción.
 */
public class FakeChessServicePort implements ChessServicePort {

    private final Map<String, Room> rooms = new LinkedHashMap<>();
    private final Map<String, String> users = new LinkedHashMap<>();
    private final Map<String, String> recoveryWords = new LinkedHashMap<>();
    private final MoveValidator validator = MoveValidator.standard();
    private String authToken;
    private int seq = 1;

    @Override
    public AuthSessionView register(String username, String password, String recoveryWord) {
        if (users.containsKey(username)) {
            throw new BackendApiException(409, "USER_ALREADY_EXISTS", "Usuario ya existe");
        }
        users.put(username, password);
        if (recoveryWord != null && !recoveryWord.isBlank()) {
            recoveryWords.put(username, recoveryWord.trim().toLowerCase());
        }
        return new AuthSessionView(username, "fake-token-" + username);
    }

    @Override
    public AuthSessionView login(String username, String password) {
        String stored = users.get(username);
        if (stored == null || !stored.equals(password)) {
            throw new BackendApiException(401, "UNAUTHORIZED", "Credenciales incorrectas");
        }
        return new AuthSessionView(username, "fake-token-" + username);
    }

    @Override
    public AuthSessionView resetPassword(String username, String recoveryWord, String newPassword) {
        String storedRecovery = recoveryWords.get(username);
        if (storedRecovery == null || recoveryWord == null
                || !storedRecovery.equals(recoveryWord.trim().toLowerCase())) {
            throw new BackendApiException(401, "UNAUTHORIZED", "Usuario o palabra de recuperación incorrectos");
        }
        users.put(username, newPassword);
        return new AuthSessionView(username, "fake-token-" + username);
    }

    @Override
    public void setAuthToken(String token) {
        this.authToken = token;
    }

    public String currentAuthToken() {
        return authToken;
    }

    @Override
    public List<RoomView> listRooms() {
        return rooms.values().stream().map(this::toView).toList();
    }

    @Override
    public RoomView createRoom(String roomName, String player, Long initialTimeSeconds, Long incrementSeconds) {
        String id = "room-" + seq;
        String code = "CODE0" + seq++;
        long initial = initialTimeSeconds != null ? initialTimeSeconds : Game.DEFAULT_INITIAL_TIME_SECONDS;
        long inc = incrementSeconds != null ? incrementSeconds : 0L;
        Room room = Room.create(id, code, roomName, Player.of(player), initial, inc);
        rooms.put(id, room);
        return toView(room);
    }

    @Override
    public RoomView joinRoom(String roomId, String player, boolean spectator) {
        Room room = requireRoom(roomId);
        if (spectator) {
            room.addSpectator(Player.of(player));
        } else if (!room.isFull()) {
            room.assignBlackPlayer(Player.of(player));
        }
        return toView(room);
    }

    @Override
    public RoomView joinRoomByCode(String code, String player, boolean spectator) {
        Room room = rooms.values().stream()
                .filter(r -> r.code().equalsIgnoreCase(code))
                .findFirst()
                .orElseThrow(() -> new BackendApiException(404, "ROOM_NOT_FOUND", "Código inexistente: " + code));
        return joinRoom(room.id(), player, spectator);
    }

    @Override
    public RoomView getRoom(String roomId) {
        return toView(requireRoom(roomId));
    }

    @Override
    public RoomView makeMove(String roomId, String player, String from, String to, String promotion) {
        Room room = requireRoom(roomId);
        Position pos = room.game().currentPosition();
        Piece promo = (promotion != null && !promotion.isBlank())
                ? Piece.of(pos.sideToMove(), promotion.trim().charAt(0))
                : null;
        Move move = Move.of(from, to, promo, player);
        ValidationResult res = validator.validate(pos, move);
        if (!res.valid()) {
            throw new BackendApiException(400, "INVALID_MOVE", res.reason());
        }
        room.game().appendMove(move);
        room.game().clearDrawOffer();
        GameStatus next = validator.evaluateStatus(pos.apply(move));
        if (next == GameStatus.CHECKMATE || next == GameStatus.STALEMATE) {
            room.game().setStatus(next);
        } else {
            Optional<String> draw = DrawDetector.detectDrawReason(room.game());
            if (draw.isPresent()) {
                room.game().setStatus(GameStatus.DRAW);
                room.game().setResultReason(draw.get());
            } else {
                room.game().setStatus(next);
            }
        }
        return toView(room);
    }

    @Override
    public HistoryView getHistory(String roomId) {
        Room room = requireRoom(roomId);
        List<ReplayStepView> steps = new ArrayList<>();
        int ply = 0;
        for (Position p : room.game()) {
            Move m = ply == 0 ? null : room.game().moves().get(ply - 1);
            MoveView mv = m == null ? null : new MoveView(ply, m.from().value(), m.to().value(),
                    m.promotion() != null ? String.valueOf(m.promotion().symbol()) : null,
                    m.player(), m.notation(), m.playedAt().toString());
            MaterialEvaluator.MaterialSummary mat = MaterialEvaluator.evaluate(p.board());
            steps.add(new ReplayStepView(ply, mv, p.sideToMove().name(), p.board().toSymbolMap(), toMaterialView(mat)));
            ply++;
        }
        return new HistoryView(
                room.id(), room.code(), room.name(),
                room.whitePlayer().username(),
                room.blackPlayer().map(Player::username).orElse(null),
                room.game().status().name(), room.game().winner(), room.game().resultReason(),
                room.game().moves().size(), steps
        );
    }

    @Override
    public RoomView resign(String roomId, String player) {
        Room room = requireRoom(roomId);
        room.game().clearDrawOffer();
        room.game().setStatus(GameStatus.RESIGNED);
        room.game().setWinner(room.whitePlayer().username().equalsIgnoreCase(player)
                ? room.blackPlayer().map(Player::username).orElse(null)
                : room.whitePlayer().username());
        return toView(room);
    }

    @Override
    public RoomView offerDraw(String roomId, String player) {
        Room room = requireRoom(roomId);
        room.game().offerDraw(player);
        return toView(room);
    }

    @Override
    public RoomView respondDraw(String roomId, String player, boolean accept) {
        Room room = requireRoom(roomId);
        room.game().clearDrawOffer();
        if (accept) {
            room.game().setStatus(GameStatus.DRAW);
            room.game().setResultReason("Tablas por acuerdo mutuo");
        }
        return toView(room);
    }

    @Override
    public RoomView sendChat(String roomId, String sender, String content) {
        Room room = requireRoom(roomId);
        room.addChatMessage(new ChatMessage(UUID.randomUUID().toString(), sender, content, Instant.now()));
        return toView(room);
    }

    private Room requireRoom(String id) {
        Room r = rooms.get(id);
        if (r == null) throw new BackendApiException(404, "ROOM_NOT_FOUND", "Sala no encontrada");
        return r;
    }

    private RoomView toView(Room room) {
        Game game = room.game();
        Position pos = game.currentPosition();
        List<MoveView> moveViews = new ArrayList<>();
        for (int i = 0; i < game.moves().size(); i++) {
            Move m = game.moves().get(i);
            moveViews.add(new MoveView(i + 1, m.from().value(), m.to().value(),
                    m.promotion() != null ? String.valueOf(m.promotion().symbol()) : null,
                    m.player(), m.notation(), m.playedAt().toString()));
        }
        Instant now = Instant.now();
        return new RoomView(
                room.id(), room.code(), room.name(),
                room.whitePlayer().username(),
                room.blackPlayer().map(Player::username).orElse(null),
                room.spectators().stream().map(Player::username).toList(),
                game.status().name(),
                pos.sideToMove().name(),
                game.winner(),
                game.resultReason(),
                game.drawOfferedBy(),
                game.initialTimeSeconds(),
                game.incrementSeconds(),
                game.effectiveRemainingMillis(Color.White, now),
                game.effectiveRemainingMillis(Color.Black, now),
                game.lastTurnStartedAt() != null ? game.lastTurnStartedAt().toString() : null,
                pos.board().toSymbolMap(),
                moveViews,
                toMaterialView(MaterialEvaluator.evaluate(pos.board())),
                room.chatMessages().stream().map(c -> new ChatMessageView(c.id(), c.sender(), c.content(), c.sentAt().toString())).toList(),
                room.createdAt().toString(),
                room.updatedAt().toString()
        );
    }

    private MaterialView toMaterialView(MaterialEvaluator.MaterialSummary m) {
        return new MaterialView(
                m.whitePoints(), m.blackPoints(), m.balance(), m.formattedBalance(),
                m.capturedByWhite().stream().map(Piece::unicode).toList(),
                m.capturedByBlack().stream().map(Piece::unicode).toList()
        );
    }
}
