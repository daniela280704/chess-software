package software.ulpgc.chess.backend.infrastructure.adapters.http.dto;

import software.ulpgc.chess.backend.architecture.usecases.GetGameHistoryUseCase;
import software.ulpgc.chess.core.domain.MaterialEvaluator;
import software.ulpgc.chess.core.model.ChatMessage;
import software.ulpgc.chess.core.model.Game;
import software.ulpgc.chess.core.model.Move;
import software.ulpgc.chess.core.model.Player;
import software.ulpgc.chess.core.model.Position;
import software.ulpgc.chess.core.model.Room;
import software.ulpgc.chess.core.model.board.Color;
import software.ulpgc.chess.core.model.board.Piece;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * DTOs de transporte HTTP/WebSocket completamente separados del modelo de dominio.
 */
public final class ApiDtos {

    private ApiDtos() {
    }

    // ---- Requests ----
    public record AuthRequest(String username, String password, String recoveryWord) {}
    public record ResetPasswordRequest(String username, String recoveryWord, String newPassword) {}
    public record CreateRoomRequest(String name, String player, Long initialTimeSeconds, Long incrementSeconds) {}
    public record JoinRoomRequest(String player, boolean spectator) {}
    public record JoinByCodeRequest(String code, String player, boolean spectator) {}
    public record MakeMoveRequest(String player, String from, String to, String promotion) {}
    public record ResignRequest(String player) {}
    public record DrawOfferRequest(String player) {}
    public record DrawRespondRequest(String player, boolean accept) {}
    public record ChatRequest(String sender, String content) {}

    // ---- Responses ----
    public record AuthResponse(String username, String token) {}
    public record ErrorDto(String code, String message) {}

    public record MoveDto(
            int number,
            String from,
            String to,
            String promotion,
            String player,
            String notation,
            String playedAt
    ) {}

    public record MaterialDto(
            int whitePoints,
            int blackPoints,
            int balance,
            String summary,
            List<String> capturedByWhite,
            List<String> capturedByBlack
    ) {
        public static MaterialDto from(MaterialEvaluator.MaterialSummary m) {
            return new MaterialDto(
                    m.whitePoints(),
                    m.blackPoints(),
                    m.balance(),
                    m.formattedBalance(),
                    m.capturedByWhite().stream().map(Piece::unicode).toList(),
                    m.capturedByBlack().stream().map(Piece::unicode).toList()
            );
        }
    }

    public record ChatMessageDto(String id, String sender, String content, String sentAt) {
        public static ChatMessageDto from(ChatMessage msg) {
            return new ChatMessageDto(msg.id(), msg.sender(), msg.content(), msg.sentAt().toString());
        }
    }

    public record RoomDto(
            String id,
            String code,
            String name,
            String whitePlayer,
            String blackPlayer,
            List<String> spectators,
            String status,
            String turn,
            String winner,
            String resultReason,
            String drawOfferedBy,
            long initialTimeSeconds,
            long incrementSeconds,
            long whiteTimeMillis,
            long blackTimeMillis,
            String lastTurnStartedAt,
            Map<String, String> board,
            List<MoveDto> moves,
            MaterialDto material,
            List<ChatMessageDto> chat,
            String createdAt,
            String updatedAt
    ) {
        public static RoomDto from(Room room) {
            Game game = room.game();
            Position current = game.currentPosition();
            MaterialEvaluator.MaterialSummary material = MaterialEvaluator.evaluate(current.board());
            List<Move> domainMoves = game.moves();
            List<MoveDto> moveDtos = new java.util.ArrayList<>();
            for (int i = 0; i < domainMoves.size(); i++) {
                Move m = domainMoves.get(i);
                moveDtos.add(new MoveDto(
                        i + 1,
                        m.from().value(),
                        m.to().value(),
                        m.promotion() != null ? String.valueOf(m.promotion().symbol()) : null,
                        m.player(),
                        m.notation(),
                        m.playedAt().toString()
                ));
            }
            Instant now = Instant.now();
            return new RoomDto(
                    room.id(),
                    room.code(),
                    room.name(),
                    room.whitePlayer().username(),
                    room.blackPlayer().map(Player::username).orElse(null),
                    room.spectators().stream().map(Player::username).toList(),
                    game.status().name(),
                    current.sideToMove().name(),
                    game.winner(),
                    game.resultReason(),
                    game.drawOfferedBy(),
                    game.initialTimeSeconds(),
                    game.incrementSeconds(),
                    game.effectiveRemainingMillis(Color.White, now),
                    game.effectiveRemainingMillis(Color.Black, now),
                    game.lastTurnStartedAt() != null ? game.lastTurnStartedAt().toString() : null,
                    current.board().toSymbolMap(),
                    moveDtos,
                    MaterialDto.from(material),
                    room.chatMessages().stream().map(ChatMessageDto::from).toList(),
                    room.createdAt().toString(),
                    room.updatedAt().toString()
            );
        }
    }

    public record ReplayStepDto(
            int ply,
            MoveDto move,
            String turn,
            Map<String, String> board,
            MaterialDto material
    ) {}

    public record HistoryDto(
            String roomId,
            String roomCode,
            String roomName,
            String whitePlayer,
            String blackPlayer,
            String status,
            String winner,
            String resultReason,
            int totalMoves,
            List<ReplayStepDto> steps
    ) {
        public static HistoryDto from(GetGameHistoryUseCase.GameHistory history) {
            Room room = history.room();
            List<ReplayStepDto> stepDtos = history.steps().stream()
                    .map(step -> {
                        Move m = step.move();
                        MoveDto moveDto = m == null ? null : new MoveDto(
                                step.ply(),
                                m.from().value(),
                                m.to().value(),
                                m.promotion() != null ? String.valueOf(m.promotion().symbol()) : null,
                                m.player(),
                                m.notation(),
                                m.playedAt().toString()
                        );
                        return new ReplayStepDto(
                                step.ply(),
                                moveDto,
                                step.position().sideToMove().name(),
                                step.position().board().toSymbolMap(),
                                MaterialDto.from(step.material())
                        );
                    })
                    .toList();
            return new HistoryDto(
                    room.id(),
                    room.code(),
                    room.name(),
                    room.whitePlayer().username(),
                    room.blackPlayer().map(Player::username).orElse(null),
                    room.game().status().name(),
                    room.game().winner(),
                    room.game().resultReason(),
                    room.game().moves().size(),
                    stepDtos
            );
        }
    }

    public record RoomEventDto(String type, RoomDto room, String player, String message) {
        public RoomEventDto(String type, RoomDto room) {
            this(type, room, null, null);
        }
    }
}
