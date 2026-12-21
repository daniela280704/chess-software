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
            return ValidationResult.invalid("There is no piece on square " + move.from());
        }
        if (piece.get().color() != position.sideToMove()) {
            return ValidationResult.invalid("It is not " + piece.get().color() + "'s turn");
        }
        return ValidationResult.ok();
    }
}
