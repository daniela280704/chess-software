package software.ulpgc.chess.core.domain;

import software.ulpgc.chess.core.model.Board;
import software.ulpgc.chess.core.model.Position;
import software.ulpgc.chess.core.model.board.Color;
import software.ulpgc.chess.core.model.board.Piece;
import software.ulpgc.chess.core.model.board.Square;

public final class CheckDetector {

    private CheckDetector() {
    }

    public static boolean isInCheck(Board board, Color kingColor) {
        return board.findKing(kingColor)
                .map(kingSquare -> isSquareAttacked(board, kingSquare, kingColor.opposite()))
                .orElse(false);
    }

    public static boolean isInCheck(Position position, Color kingColor) {
        return isInCheck(position.board(), kingColor);
    }

    public static boolean isSquareAttacked(Board board, Square target, Color attackerColor) {
        return board.pieces().entrySet().stream()
                .filter(entry -> entry.getValue().color() == attackerColor)
                .anyMatch(entry -> attacks(board, entry.getKey(), entry.getValue(), target));
    }

    private static boolean attacks(Board board, Square from, Piece piece, Square target) {
        if (from.equals(target)) {
            return false;
        }
        int df = target.fileIndex() - from.fileIndex();
        int dr = target.rankIndex() - from.rankIndex();
        int adf = Math.abs(df);
        int adr = Math.abs(dr);

        if (piece.isPawn()) {
            int direction = piece.isWhite() ? 1 : -1;
            return dr == direction && adf == 1;
        }
        if (piece.isKnight()) {
            return (adf == 1 && adr == 2) || (adf == 2 && adr == 1);
        }
        if (piece.isBishop()) {
            return adf == adr && board.isPathClear(from, target);
        }
        if (piece.isRook()) {
            return (adf == 0 || adr == 0) && board.isPathClear(from, target);
        }
        if (piece.isQueen()) {
            return (adf == adr || adf == 0 || adr == 0) && board.isPathClear(from, target);
        }
        if (piece.isKing()) {
            return adf <= 1 && adr <= 1;
        }
        return false;
    }
}
