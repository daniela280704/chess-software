package software.ulpgc.chess.core;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.core.domain.MoveValidator;
import software.ulpgc.chess.core.domain.ValidationResult;
import software.ulpgc.chess.core.model.GameStatus;
import software.ulpgc.chess.core.model.Move;
import software.ulpgc.chess.core.model.Position;
import software.ulpgc.chess.core.model.board.Square;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MoveValidatorTest {

    private final MoveValidator validator = MoveValidator.standard();

    @Test
    void allowsStandardOpeningMovesAndRejectsWrongTurn() {
        Position start = Position.initial();
        assertTrue(validator.validate(start, Move.of("e2", "e4")).valid());
        assertTrue(validator.validate(start, Move.of("g1", "f3")).valid());

        ValidationResult wrongTurn = validator.validate(start, Move.of("e7", "e5"));
        assertFalse(wrongTurn.valid());
        assertNotNull(wrongTurn.reason());
    }

    @Test
    void rejectsBlockedPathAndFriendlyCapture() {
        Position start = Position.initial();
        assertFalse(validator.validate(start, Move.of("a1", "a3")).valid());
        assertFalse(validator.validate(start, Move.of("a1", "a2")).valid());
        assertFalse(validator.validate(start, Move.of("e2", "e5")).valid());
    }

    @Test
    void detectsScholarsMateAsCheckmate() {
        Position pos = Position.initial();
        List<Move> scholarsMate = List.of(
                Move.of("e2", "e4"),
                Move.of("e7", "e5"),
                Move.of("f1", "c4"),
                Move.of("b8", "c6"),
                Move.of("d1", "h5"),
                Move.of("g8", "f6"),
                Move.of("h5", "f7")
        );

        for (Move move : scholarsMate) {
            ValidationResult res = validator.validate(pos, move);
            assertTrue(res.valid(), "Movimiento debería ser legal: " + move + " -> " + res.reason());
            pos = pos.apply(move);
        }

        assertEquals(GameStatus.CHECKMATE, validator.evaluateStatus(pos));
    }

    @Test
    void rejectsMoveThatLeavesOwnKingInCheck() {
        Position pos = Position.initial();
        pos = pos.apply(Move.of("e2", "e4"));
        pos = pos.apply(Move.of("f7", "f6"));
        pos = pos.apply(Move.of("d1", "h5"));
        // Black is in check from Qh5. Playing a7-a6 does not resolve check!
        ValidationResult res = validator.validate(pos, Move.of("a7", "a6"));
        assertFalse(res.valid());
        assertTrue(res.reason().toLowerCase().contains("jaque"));

        // Blocking with g7-g6 is legal
        assertTrue(validator.validate(pos, Move.of("g7", "g6")).valid());
    }

    @Test
    void allowsKingsideCastlingWhenPathIsClear() {
        Position pos = Position.initial();
        pos = pos.apply(Move.of("e2", "e4"));
        pos = pos.apply(Move.of("e7", "e5"));
        pos = pos.apply(Move.of("g1", "f3"));
        pos = pos.apply(Move.of("b8", "c6"));
        pos = pos.apply(Move.of("f1", "c4"));
        pos = pos.apply(Move.of("g8", "f6"));

        ValidationResult castle = validator.validate(pos, Move.of("e1", "g1"));
        assertTrue(castle.valid(), "Enroque corto debería ser válido: " + castle.reason());

        Position afterCastle = pos.apply(Move.of("e1", "g1"));
        assertTrue(afterCastle.board().pieceAt(Square.of("g1")).isPresent());
        assertTrue(afterCastle.board().pieceAt(Square.of("f1")).isPresent());
    }
}
