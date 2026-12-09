package software.ulpgc.chess.frontend.architecture.model;

import software.ulpgc.chess.core.model.Board;
import software.ulpgc.chess.core.model.board.Color;

import java.util.List;
import java.util.Map;

/**
 * Modelos de vista del frontend desacoplados del protocolo de transporte y de Swing.
 */
public final class FrontendModels {

    private FrontendModels() {
    }

    public static class BackendApiException extends RuntimeException {
        private final int statusCode;
        private final String errorCode;

        public BackendApiException(int statusCode, String errorCode, String message) {
            super(message);
            this.statusCode = statusCode;
            this.errorCode = errorCode;
        }

        public int statusCode() {
            return statusCode;
        }

        public String errorCode() {
            return errorCode;
        }
    }

    public record MoveView(
            int number,
            String from,
            String to,
            String promotion,
            String player,
            String notation,
            String playedAt
    ) {}

    public record MaterialView(
            int whitePoints,
            int blackPoints,
            int balance,
            String summary,
            List<String> capturedByWhite,
            List<String> capturedByBlack
    ) {}

    public record ChatMessageView(String id, String sender, String content, String sentAt) {}

    public record RoomView(
            String id,
            String code,
            String name,
            String whitePlayer,
            String blackPlayer,
            List<String> spectators,
            String status,
            String turn,
            String winner,
            Map<String, String> board,
            List<MoveView> moves,
            MaterialView material,
            List<ChatMessageView> chat,
            String createdAt,
            String updatedAt
    ) {
        public Board toBoard() {
            return Board.fromSymbolMap(board);
        }

        public Color turnColor() {
            return "Black".equalsIgnoreCase(turn) ? Color.Black : Color.White;
        }

        public boolean isWhite(String username) {
            return username != null && username.equalsIgnoreCase(whitePlayer);
        }

        public boolean isBlack(String username) {
            return username != null && blackPlayer != null && username.equalsIgnoreCase(blackPlayer);
        }

        public boolean isSpectator(String username) {
            return !isWhite(username) && !isBlack(username);
        }

        public MoveView lastMove() {
            return (moves == null || moves.isEmpty()) ? null : moves.get(moves.size() - 1);
        }
    }

    public record ReplayStepView(
            int ply,
            MoveView move,
            String turn,
            Map<String, String> board,
            MaterialView material
    ) {
        public Board toBoard() {
            return Board.fromSymbolMap(board);
        }
    }

    public record HistoryView(
            String roomId,
            String roomCode,
            String roomName,
            String whitePlayer,
            String blackPlayer,
            String status,
            String winner,
            int totalMoves,
            List<ReplayStepView> steps
    ) {}

    public record RoomEventView(String type, RoomView room, String player, String message) {
        public RoomEventView(String type, RoomView room) {
            this(type, room, null, null);
        }
    }
}
