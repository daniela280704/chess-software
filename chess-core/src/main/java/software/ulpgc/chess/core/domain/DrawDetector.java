package software.ulpgc.chess.core.domain;

import software.ulpgc.chess.core.model.Board;
import software.ulpgc.chess.core.model.CastlingRight;
import software.ulpgc.chess.core.model.Game;
import software.ulpgc.chess.core.model.Move;
import software.ulpgc.chess.core.model.Position;
import software.ulpgc.chess.core.model.board.Color;
import software.ulpgc.chess.core.model.board.Piece;
import software.ulpgc.chess.core.model.board.Square;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Detector for official FIDE automatic draw rules:
 * insufficient material, threefold position repetition, and the fifty-move rule.
 */
public final class DrawDetector {

    public static final int FIFTY_MOVE_HALF_MOVES = 100;

    private record RepetitionKey(
            Map<Square, Piece> pieces,
            Color sideToMove,
            Set<CastlingRight> castlingRights,
            Square effectiveEnPassant
    ) {}

    private DrawDetector() {
    }

    public static Optional<String> detectDrawReason(Game game) {
        Position current = game.currentPosition();
        if (isInsufficientMaterial(current.board())) {
            return Optional.of("Draw by insufficient material");
        }
        if (isThreefoldRepetition(game)) {
            return Optional.of("Draw by threefold repetition");
        }
        if (isFiftyMoveRule(game)) {
            return Optional.of("Draw by fifty-move rule");
        }
        return Optional.empty();
    }

    /**
     * Checks dead positions due to insufficient material according to FIDE rules:
     * King vs King, King+Bishop vs King, King+Knight vs King, and King+Bishop vs King+Bishop
     * when both bishops move on squares of the same color.
     */
    public static boolean isInsufficientMaterial(Board board) {
        List<Map.Entry<Square, Piece>> minors = new ArrayList<>();
        for (Map.Entry<Square, Piece> entry : board.pieces().entrySet()) {
            Piece p = entry.getValue();
            if (p.isKing()) {
                continue;
            }
            if (p.isPawn() || p.isRook() || p.isQueen()) {
                return false;
            }
            minors.add(entry);
        }
        if (minors.size() <= 1) {
            // K vs K, K+N vs K, K+B vs K
            return true;
        }
        if (minors.size() == 2) {
            Map.Entry<Square, Piece> first = minors.get(0);
            Map.Entry<Square, Piece> second = minors.get(1);
            // K+B vs K+B with bishops on same-colored squares
            if (first.getValue().isBishop() && second.getValue().isBishop()
                    && first.getValue().color() != second.getValue().color()) {
                return squareColorParity(first.getKey()) == squareColorParity(second.getKey());
            }
        }
        return false;
    }

    /**
     * Detects whether the same position (pieces, side to move, castling rights, and effective en passant)
     * has occurred 3 or more times during the game.
     */
    public static boolean isThreefoldRepetition(Game game) {
        Map<RepetitionKey, Integer> counts = new HashMap<>();
        for (Position pos : game) {
            RepetitionKey key = repetitionKey(pos);
            int nextCount = counts.getOrDefault(key, 0) + 1;
            if (nextCount >= 3) {
                return true;
            }
            counts.put(key, nextCount);
        }
        return false;
    }

    /**
     * Detects the fifty-move rule (100 consecutive half-moves
     * without a pawn move or capture).
     */
    public static boolean isFiftyMoveRule(Game game) {
        return halfMoveClock(game) >= FIFTY_MOVE_HALF_MOVES;
    }

    public static int halfMoveClock(Game game) {
        int clock = 0;
        Position pos = Position.initial();
        for (Move move : game.moves()) {
            Piece moving = pos.board().pieceAt(move.from()).orElse(null);
            boolean isPawnMove = moving != null && moving.isPawn();
            boolean isCapture = pos.board().pieceAt(move.to()).isPresent()
                    || (isPawnMove && move.to().equals(pos.state().enPassantTarget()));
            if (isPawnMove || isCapture) {
                clock = 0;
            } else {
                clock++;
            }
            pos = pos.apply(move);
        }
        return clock;
    }

    private static RepetitionKey repetitionKey(Position pos) {
        Square ep = pos.state().enPassantTarget();
        Square effectiveEp = (ep != null && hasEnemyPawnAbleToCaptureEnPassant(pos, ep)) ? ep : null;
        return new RepetitionKey(
                pos.board().pieces(),
                pos.sideToMove(),
                pos.state().castlingRights(),
                effectiveEp
        );
    }

    private static boolean hasEnemyPawnAbleToCaptureEnPassant(Position pos, Square epTarget) {
        Color mover = pos.sideToMove();
        Piece expectedPawn = mover == Color.White ? Piece.WhitePawn : Piece.BlackPawn;
        int pawnRank = mover == Color.White ? epTarget.rankIndex() - 1 : epTarget.rankIndex() + 1;
        if (pawnRank < 0 || pawnRank > 7) {
            return false;
        }
        int targetFile = epTarget.fileIndex();
        for (int df : new int[]{-1, 1}) {
            int f = targetFile + df;
            if (f >= 0 && f <= 7) {
                Square candidate = Square.of(f, pawnRank);
                if (pos.board().pieceAt(candidate).orElse(null) == expectedPawn) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int squareColorParity(Square sq) {
        return (sq.fileIndex() + sq.rankIndex()) % 2;
    }
}
