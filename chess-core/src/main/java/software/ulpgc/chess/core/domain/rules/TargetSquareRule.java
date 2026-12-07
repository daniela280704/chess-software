package software.ulpgc.chess.core.domain.rules;

import software.ulpgc.chess.core.domain.Rule;
import software.ulpgc.chess.core.domain.ValidationResult;
import software.ulpgc.chess.core.model.Move;
import software.ulpgc.chess.core.model.Position;
import software.ulpgc.chess.core.model.board.Piece;

import java.util.Optional;

public class TargetSquareRule implements Rule {

    @Override
    public ValidationResult check(Position position, Move move) {
        if (move.from().equals(move.to())) {
            return ValidationResult.invalid("La casilla de origen y destino no pueden ser la misma");
        }
        Optional<Piece> origin = position.board().pieceAt(move.from());
        Optional<Piece> target = position.board().pieceAt(move.to());
        if (origin.isPresent() && target.isPresent() && origin.get().color() == target.get().color()) {
            return ValidationResult.invalid("No puedes capturar una pieza propia en " + move.to());
        }
        return ValidationResult.ok();
    }
}
