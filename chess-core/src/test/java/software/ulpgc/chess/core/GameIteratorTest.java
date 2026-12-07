package software.ulpgc.chess.core;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.core.model.Game;
import software.ulpgc.chess.core.model.Move;
import software.ulpgc.chess.core.model.Position;
import software.ulpgc.chess.core.model.board.Piece;
import software.ulpgc.chess.core.model.board.Square;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameIteratorTest {

    @Test
    void iteratesThroughInitialAndEverySubsequentPosition() {
        Game game = new Game();
        game.appendMove(Move.of("e2", "e4"));
        game.appendMove(Move.of("e7", "e5"));
        game.appendMove(Move.of("g1", "f3"));

        List<Position> positions = game.allPositions();
        assertEquals(4, positions.size());
        assertEquals(Piece.WhitePawn, positions.get(0).board().pieceAt(Square.of("e2")).orElseThrow());
        assertEquals(Piece.WhitePawn, positions.get(1).board().pieceAt(Square.of("e4")).orElseThrow());
        assertEquals(Piece.BlackPawn, positions.get(2).board().pieceAt(Square.of("e5")).orElseThrow());
        assertEquals(Piece.WhiteKnight, positions.get(3).board().pieceAt(Square.of("f3")).orElseThrow());
    }
}
