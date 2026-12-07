package software.ulpgc.chess.core.domain;

import software.ulpgc.chess.core.model.Board;
import software.ulpgc.chess.core.model.board.Color;
import software.ulpgc.chess.core.model.board.Piece;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Aportación propia: Evaluador de balance material y piezas capturadas.
 * Utiliza Java Streams para calcular puntuaciones de forma declarativa y pura.
 */
public final class MaterialEvaluator {

    public record MaterialSummary(
            int whitePoints,
            int blackPoints,
            int balance,
            List<Piece> capturedByWhite,
            List<Piece> capturedByBlack
    ) {
        public String formattedBalance() {
            if (balance > 0) return "+" + balance + " Blancas";
            if (balance < 0) return "+" + Math.abs(balance) + " Negras";
            return "Igualado (0)";
        }
    }

    private MaterialEvaluator() {
    }

    public static MaterialSummary evaluate(Board board) {
        int whitePoints = board.pieces().values().stream()
                .filter(Piece::isWhite)
                .mapToInt(Piece::materialValue)
                .sum();

        int blackPoints = board.pieces().values().stream()
                .filter(Piece::isBlack)
                .mapToInt(Piece::materialValue)
                .sum();

        Map<Piece, Long> initialCounts = countPieces(Board.startingPosition());
        Map<Piece, Long> currentCounts = countPieces(board);

        List<Piece> capturedByWhite = missingPiecesOfColor(initialCounts, currentCounts, Color.Black);
        List<Piece> capturedByBlack = missingPiecesOfColor(initialCounts, currentCounts, Color.White);

        return new MaterialSummary(
                whitePoints,
                blackPoints,
                whitePoints - blackPoints,
                List.copyOf(capturedByWhite),
                List.copyOf(capturedByBlack)
        );
    }

    private static Map<Piece, Long> countPieces(Board board) {
        Map<Piece, Long> counts = new EnumMap<>(Piece.class);
        for (Piece piece : board.pieces().values()) {
            counts.merge(piece, 1L, Long::sum);
        }
        return counts;
    }

    private static List<Piece> missingPiecesOfColor(
            Map<Piece, Long> initial,
            Map<Piece, Long> current,
            Color lostColor
    ) {
        List<Piece> missing = new ArrayList<>();
        initial.entrySet().stream()
                .filter(e -> e.getKey().color() == lostColor && !e.getKey().isKing())
                .sorted(Comparator.comparingInt((Map.Entry<Piece, Long> e) -> e.getKey().materialValue()).reversed())
                .forEach(entry -> {
                    long diff = entry.getValue() - current.getOrDefault(entry.getKey(), 0L);
                    for (int i = 0; i < diff; i++) {
                        missing.add(entry.getKey());
                    }
                });
        return missing;
    }
}
