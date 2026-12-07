package software.ulpgc.chess.core;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.core.domain.MaterialEvaluator;
import software.ulpgc.chess.core.model.Move;
import software.ulpgc.chess.core.model.Position;
import software.ulpgc.chess.core.model.board.Piece;

import static org.junit.jupiter.api.Assertions.*;

class MaterialEvaluatorTest {

    @Test
    void computesBalancedInitialMaterialAndCapturedPiecesAfterCapture() {
        Position pos = Position.initial();
        MaterialEvaluator.MaterialSummary initial = MaterialEvaluator.evaluate(pos.board());
        assertEquals(39, initial.whitePoints());
        assertEquals(39, initial.blackPoints());
        assertEquals(0, initial.balance());
        assertTrue(initial.capturedByWhite().isEmpty());

        pos = pos.apply(Move.of("e2", "e4"));
        pos = pos.apply(Move.of("d7", "d5"));
        pos = pos.apply(Move.of("e4", "d5"));

        MaterialEvaluator.MaterialSummary afterCapture = MaterialEvaluator.evaluate(pos.board());
        assertEquals(39, afterCapture.whitePoints());
        assertEquals(38, afterCapture.blackPoints());
        assertEquals(1, afterCapture.balance());
        assertEquals(1, afterCapture.capturedByWhite().size());
        assertEquals(Piece.BlackPawn, afterCapture.capturedByWhite().get(0));
    }
}
