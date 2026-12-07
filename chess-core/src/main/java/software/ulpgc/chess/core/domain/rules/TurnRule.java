package software.ulpgc.chess.core.domain.rules;

import software.ulpgc.chess.core.domain.Rule;
import software.ulpgc.chess.core.domain.ValidationResult;
import software.ulpgc.chess.core.model.Move;
import software.ulpgc.chess.core.model.Position;
import software.ulpgc.chess.core.model.board.Piece;

import java.util.Optional;

public class TurnRule implements Rule {

    @Override
    public ValidationResult check(Position position, Move move) {
        Optional<Piece> piece = position.board().pieceAt(move.from());
        if (piece.isEmpty()) {
            return ValidationResult.invalid("No hay ninguna pieza en la casilla " + move.from());
        }
        if (piece.get().color() != position.sideToMove()) {
            return ValidationResult.invalid("No es el turno de las piezas " + piece.get().color());
        }
        return ValidationResult.ok();
    }
}
