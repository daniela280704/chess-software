package software.ulpgc.chess.core;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.core.domain.DrawDetector;
import software.ulpgc.chess.core.domain.MoveValidator;
import software.ulpgc.chess.core.model.Board;
import software.ulpgc.chess.core.model.Game;
import software.ulpgc.chess.core.model.GameStatus;
import software.ulpgc.chess.core.model.Move;
import software.ulpgc.chess.core.model.board.Color;
import software.ulpgc.chess.core.model.board.Piece;
import software.ulpgc.chess.core.model.board.Square;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DrawDetectorTest {

    @Test
    void detectsInsufficientMaterialForFideDeadPositions() {
        Board kVsK = new Board(Map.of(Square.of("e1"), Piece.WhiteKing, Square.of("e8"), Piece.BlackKing));
        assertTrue(DrawDetector.isInsufficientMaterial(kVsK));

        Board knVsK = new Board(Map.of(
                Square.of("e1"), Piece.WhiteKing,
                Square.of("f3"), Piece.WhiteKnight,
                Square.of("e8"), Piece.BlackKing));
        assertTrue(DrawDetector.isInsufficientMaterial(knVsK));

        Board kbVsKbSameColor = new Board(Map.of(
                Square.of("e1"), Piece.WhiteKing,
                Square.of("c1"), Piece.WhiteBishop, // dark (2+0=2)
                Square.of("e8"), Piece.BlackKing,
                Square.of("f8"), Piece.BlackBishop  // dark (5+7=12)
        ));
        assertTrue(DrawDetector.isInsufficientMaterial(kbVsKbSameColor));

        Board kbVsKbOppositeColor = new Board(Map.of(
                Square.of("e1"), Piece.WhiteKing,
                Square.of("c1"), Piece.WhiteBishop, // even
                Square.of("e8"), Piece.BlackKing,
                Square.of("c8"), Piece.BlackBishop  // odd
        ));
        assertFalse(DrawDetector.isInsufficientMaterial(kbVsKbOppositeColor));

        Board krVsK = new Board(Map.of(
                Square.of("e1"), Piece.WhiteKing,
                Square.of("a1"), Piece.WhiteRook,
                Square.of("e8"), Piece.BlackKing));
        assertFalse(DrawDetector.isInsufficientMaterial(krVsK));
    }

    @Test
    void detectsThreefoldRepetition() {
        Game game = new Game();
        MoveValidator validator = MoveValidator.standard();
        String[][] cycle = {
                {"g1", "f3"}, {"g8", "f6"}, {"f3", "g1"}, {"f6", "g8"},
                {"g1", "f3"}, {"g8", "f6"}, {"f3", "g1"}, {"f6", "g8"}
        };
        for (String[] mv : cycle) {
            Move move = Move.of(mv[0], mv[1]);
            assertTrue(validator.validate(game.currentPosition(), move).valid());
            game.appendMove(move);
        }

        assertTrue(DrawDetector.isThreefoldRepetition(game));
        assertEquals(GameStatus.DRAW, validator.evaluateGameStatus(game));
        assertEquals("Tablas por triple repetición", DrawDetector.detectDrawReason(game).orElseThrow());
    }

    @Test
    void detectsFiftyMoveRuleAndResetsOnPawnMove() {
        Game game = new Game();
        // 25 ciclos de 4 medias jugadas con caballos = 100 medias jugadas sin peón ni captura
        for (int i = 0; i < 25; i++) {
            game.appendMove(Move.of("g1", "f3"));
            game.appendMove(Move.of("g8", "f6"));
            game.appendMove(Move.of("f3", "g1"));
            game.appendMove(Move.of("f6", "g8"));
        }
        assertEquals(100, DrawDetector.halfMoveClock(game));
        assertTrue(DrawDetector.isFiftyMoveRule(game));

        // Un movimiento de peón reinicia el contador de 50 movimientos a 0
        game.appendMove(Move.of("e2", "e4"));
        assertEquals(0, DrawDetector.halfMoveClock(game));
        assertFalse(DrawDetector.isFiftyMoveRule(game));
    }

    @Test
    void gameClockTracksTimeIncrementAndFlagFall() {
        Game game = new Game(10, 2);
        game.setStatus(GameStatus.IN_PROGRESS);
        Instant t0 = Instant.parse("2026-12-09T12:00:00Z");
        game.startClockIfNeeded(t0);

        // Blancas tardan 4 segundos y reciben +2s de incremento -> 8s restantes
        boolean flagged = game.consumeTurnTime(Color.White, t0.plusSeconds(4));
        assertFalse(flagged);
        assertEquals(8_000L, game.whiteTimeMillis());

        // Negras tardan 11 segundos (>10s) -> caída de bandera
        boolean blackFlagged = game.consumeTurnTime(Color.Black, t0.plusSeconds(15));
        assertTrue(blackFlagged);
        assertEquals(0L, game.blackTimeMillis());
    }
}
