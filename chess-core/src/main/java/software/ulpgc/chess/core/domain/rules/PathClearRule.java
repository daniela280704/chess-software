package software.ulpgc.chess.core.domain.rules;

import software.ulpgc.chess.core.domain.Rule;
import software.ulpgc.chess.core.domain.ValidationResult;
import software.ulpgc.chess.core.model.Move;
import software.ulpgc.chess.core.model.Position;
import software.ulpgc.chess.core.model.board.Piece;

public class PathClearRule implements Rule {

    @Override
    public ValidationResult check(Position position, Move move) {
        Piece piece = position.board().pieceAt(move.from()).orElse(null);
        if (piece == null || piece.isKnight() || piece.isKing() || piece.isPawn()) {
            return ValidationResult.ok();
        }
        if (!position.board().isPathClear(move.from(), move.to())) {
            return ValidationResult.invalid("La trayectoria entre " + move.from() + " y " + move.to() + " está bloqueada");
        }
        return ValidationResult.ok();
    }
}
