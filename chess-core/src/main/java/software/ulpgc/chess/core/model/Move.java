package software.ulpgc.chess.core.model;

import software.ulpgc.chess.core.model.board.Piece;
import software.ulpgc.chess.core.model.board.Square;

import java.time.Instant;
import java.util.Objects;

public record Move(
        Square from,
        Square to,
        Piece promotion,
        String player,
        String notation,
        Instant playedAt
) {

    public Move {
        Objects.requireNonNull(from, "Origin square cannot be null");
        Objects.requireNonNull(to, "Destination square cannot be null");
        if (playedAt == null) {
            playedAt = Instant.now();
        }
        if (notation == null || notation.isBlank()) {
            notation = from.value() + "-" + to.value()
                    + (promotion != null ? "=" + Character.toUpperCase(promotion.symbol()) : "");
        }
    }

    public static Move of(Square from, Square to) {
        return new Move(from, to, null, null, null, Instant.now());
    }

    public static Move of(String from, String to) {
        return of(Square.of(from), Square.of(to));
    }

    public static Move of(String from, String to, Piece promotion, String player) {
        return new Move(Square.of(from), Square.of(to), promotion, player, null, Instant.now());
    }

    public String uci() {
        String base = from.value() + to.value();
        return promotion != null ? base + Character.toLowerCase(promotion.symbol()) : base;
    }
}
