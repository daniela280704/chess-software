package software.ulpgc.chess.core.domain.rules;

import software.ulpgc.chess.core.domain.CheckDetector;
import software.ulpgc.chess.core.domain.Rule;
import software.ulpgc.chess.core.domain.ValidationResult;
import software.ulpgc.chess.core.model.Board;
import software.ulpgc.chess.core.model.CastlingRight;
import software.ulpgc.chess.core.model.Move;
import software.ulpgc.chess.core.model.Position;
import software.ulpgc.chess.core.model.board.Color;
import software.ulpgc.chess.core.model.board.Piece;
import software.ulpgc.chess.core.model.board.Square;

public class PieceMovementRule implements Rule {

    @Override
    public ValidationResult check(Position position, Move move) {
        Board board = position.board();
        Piece piece = board.pieceAt(move.from()).orElse(null);
        if (piece == null) {
            return ValidationResult.invalid("No hay pieza en la casilla de origen");
        }

        int df = move.to().fileIndex() - move.from().fileIndex();
        int dr = move.to().rankIndex() - move.from().rankIndex();
        int adf = Math.abs(df);
        int adr = Math.abs(dr);

        if (piece.isPawn()) {
            return checkPawn(position, piece, move, df, dr);
        }
        if (piece.isKnight()) {
            return ((adf == 1 && adr == 2) || (adf == 2 && adr == 1))
                    ? ValidationResult.ok()
                    : ValidationResult.invalid("Movimiento ilegal de caballo");
        }
        if (piece.isBishop()) {
            return (adf == adr && adf > 0)
                    ? ValidationResult.ok()
                    : ValidationResult.invalid("Movimiento ilegal de alfil");
        }
        if (piece.isRook()) {
            return ((adf == 0 || adr == 0) && (adf + adr > 0))
                    ? ValidationResult.ok()
                    : ValidationResult.invalid("Movimiento ilegal de torre");
        }
        if (piece.isQueen()) {
            return (adf == adr || adf == 0 || adr == 0)
                    ? ValidationResult.ok()
                    : ValidationResult.invalid("Movimiento ilegal de dama");
        }
        if (piece.isKing()) {
            return checkKing(position, piece, move, df, dr);
        }
        return ValidationResult.invalid("Pieza desconocida");
    }

    private ValidationResult checkPawn(Position position, Piece pawn, Move move, int df, int dr) {
        Board board = position.board();
        int direction = pawn.isWhite() ? 1 : -1;
        int startRank = pawn.isWhite() ? 1 : 6;

        // Validate promotion piece if provided
        if (move.promotion() != null) {
            if (!move.to().isLastRank()) {
                return ValidationResult.invalid("Solo se puede coronar al alcanzar la última fila");
            }
            if (move.promotion().color() != pawn.color() || move.promotion().isKing() || move.promotion().isPawn()) {
                return ValidationResult.invalid("Pieza de coronación inválida: " + move.promotion());
            }
        }

        // Single step forward
        if (df == 0 && dr == direction && board.pieceAt(move.to()).isEmpty()) {
            return ValidationResult.ok();
        }
        // Double step from starting rank
        if (df == 0 && dr == 2 * direction && move.from().rankIndex() == startRank
                && board.pieceAt(move.to()).isEmpty()) {
            Square intermediate = Square.of(move.from().fileIndex(), move.from().rankIndex() + direction);
            if (board.pieceAt(intermediate).isEmpty()) {
                return ValidationResult.ok();
            }
        }
        // Diagonal capture or en passant
        if (Math.abs(df) == 1 && dr == direction) {
            boolean normalCapture = board.pieceAt(move.to())
                    .map(target -> target.color() != pawn.color())
                    .orElse(false);
            boolean enPassant = move.to().equals(position.state().enPassantTarget());
            if (normalCapture || enPassant) {
                return ValidationResult.ok();
            }
        }
        return ValidationResult.invalid("Movimiento ilegal de peón");
    }

    private ValidationResult checkKing(Position position, Piece king, Move move, int df, int dr) {
        int adf = Math.abs(df);
        int adr = Math.abs(dr);
        if (adf <= 1 && adr <= 1) {
            return ValidationResult.ok();
        }
        // Castling
        if (adr == 0 && adf == 2) {
            boolean kingSide = df > 0;
            CastlingRight needed = king.isWhite()
                    ? (kingSide ? CastlingRight.WHITE_KING_SIDE : CastlingRight.WHITE_QUEEN_SIDE)
                    : (kingSide ? CastlingRight.BLACK_KING_SIDE : CastlingRight.BLACK_QUEEN_SIDE);

            if (!position.state().canCastle(needed)) {
                return ValidationResult.invalid("Derecho de enroque no disponible");
            }
            int rank = move.from().rankIndex();
            Square rookSquare = Square.of(kingSide ? 7 : 0, rank);
            Piece expectedRook = king.isWhite() ? Piece.WhiteRook : Piece.BlackRook;
            if (position.board().pieceAt(rookSquare).orElse(null) != expectedRook) {
                return ValidationResult.invalid("No hay torre disponible para el enroque");
            }
            if (!position.board().isPathClear(move.from(), rookSquare)) {
                return ValidationResult.invalid("El camino del enroque está bloqueado");
            }
            Color enemy = king.color().opposite();
            Square transit = Square.of(kingSide ? 5 : 3, rank);
            if (CheckDetector.isSquareAttacked(position.board(), move.from(), enemy)
                    || CheckDetector.isSquareAttacked(position.board(), transit, enemy)
                    || CheckDetector.isSquareAttacked(position.board(), move.to(), enemy)) {
                return ValidationResult.invalid("No se puede enrocar estando en jaque o atravesando casillas atacadas");
            }
            return ValidationResult.ok();
        }
        return ValidationResult.invalid("Movimiento ilegal de rey");
    }
}
