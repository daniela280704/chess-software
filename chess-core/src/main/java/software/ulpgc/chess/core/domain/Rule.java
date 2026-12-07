package software.ulpgc.chess.core.domain;

import software.ulpgc.chess.core.model.Move;
import software.ulpgc.chess.core.model.Position;

@FunctionalInterface
public interface Rule {
    ValidationResult check(Position position, Move move);
}
