package software.ulpgc.chess.core.domain.rules;

import software.ulpgc.chess.core.domain.CheckDetector;
import software.ulpgc.chess.core.domain.Rule;
import software.ulpgc.chess.core.domain.ValidationResult;
import software.ulpgc.chess.core.model.Move;
import software.ulpgc.chess.core.model.Position;
import software.ulpgc.chess.core.model.board.Color;

public class KingSafetyRule implements Rule {

    @Override
    public ValidationResult check(Position position, Move move) {
        Color mover = position.sideToMove();
        Position next = position.apply(move);
        if (CheckDetector.isInCheck(next, mover)) {
            return ValidationResult.invalid("El movimiento deja al propio rey en jaque");
        }
        return ValidationResult.ok();
    }
}
