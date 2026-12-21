package software.ulpgc.chess.core.model;

import software.ulpgc.chess.core.model.board.Color;
import software.ulpgc.chess.core.model.board.Square;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

public record State(Color side, Set<CastlingRight> castlingRights, Square enPassantTarget) {

    public State {
        Objects.requireNonNull(side, "Side to move cannot be null");
        castlingRights = castlingRights == null ? Set.of() : Set.copyOf(castlingRights);
    }

    public static State initial() {
        return new State(Color.White, EnumSet.allOf(CastlingRight.class), null);
    }

    public boolean canCastle(CastlingRight right) {
        return castlingRights.contains(right);
    }
}
