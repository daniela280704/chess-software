package software.ulpgc.chess.core.model;

import software.ulpgc.chess.core.model.board.Color;
import software.ulpgc.chess.core.model.board.Piece;
import software.ulpgc.chess.core.model.board.Square;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

public record Position(Board board, State state) {

    public Position {
        Objects.requireNonNull(board, "El tablero no puede ser nulo");
        Objects.requireNonNull(state, "El estado no puede ser nulo");
    }

    public static Position initial() {
        return new Position(Board.startingPosition(), State.initial());
    }

    public Color sideToMove() {
        return state.side();
    }

    public Position apply(Move move) {
        Piece moving = board.pieceAt(move.from())
                .orElseThrow(() -> new IllegalArgumentException("No hay ninguna pieza en " + move.from()));

        Board nextBoard = board;
        Square enPassantNext = null;

        // En passant capture
        if (moving.isPawn() && move.to().equals(state.enPassantTarget()) && board.pieceAt(move.to()).isEmpty()) {
            Square capturedPawnSquare = Square.of(move.to().fileIndex(), move.from().rankIndex());
            nextBoard = nextBoard.without(capturedPawnSquare);
        }

        // Castling rook shift
        if (moving.isKing() && Math.abs(move.to().fileIndex() - move.from().fileIndex()) == 2) {
            int rank = move.from().rankIndex();
            boolean kingSide = move.to().fileIndex() > move.from().fileIndex();
            Square rookFrom = Square.of(kingSide ? 7 : 0, rank);
            Square rookTo = Square.of(kingSide ? 5 : 3, rank);
            Piece rook = board.pieceAt(rookFrom)
                    .orElseThrow(() -> new IllegalStateException("Torre no encontrada para enroque en " + rookFrom));
            nextBoard = nextBoard.next(rookFrom, rookTo, rook);
        }

        // Pawn promotion
        Piece placedPiece = moving;
        if (moving.isPawn() && move.to().isLastRank()) {
            placedPiece = move.promotion() != null
                    ? move.promotion()
                    : (moving.isWhite() ? Piece.WhiteQueen : Piece.BlackQueen);
        }

        nextBoard = nextBoard.next(move.from(), move.to(), placedPiece);

        // Double pawn push sets en passant target
        if (moving.isPawn() && Math.abs(move.to().rankIndex() - move.from().rankIndex()) == 2) {
            int midRank = (move.from().rankIndex() + move.to().rankIndex()) / 2;
            enPassantNext = Square.of(move.from().fileIndex(), midRank);
        }

        Set<CastlingRight> updatedRights = updateCastlingRights(state.castlingRights(), moving, move);
        return new Position(nextBoard, new State(state.side().opposite(), updatedRights, enPassantNext));
    }

    private static Set<CastlingRight> updateCastlingRights(Set<CastlingRight> current, Piece moving, Move move) {
        EnumSet<CastlingRight> rights = current.isEmpty()
                ? EnumSet.noneOf(CastlingRight.class)
                : EnumSet.copyOf(current);

        if (moving == Piece.WhiteKing) {
            rights.remove(CastlingRight.WHITE_KING_SIDE);
            rights.remove(CastlingRight.WHITE_QUEEN_SIDE);
        } else if (moving == Piece.BlackKing) {
            rights.remove(CastlingRight.BLACK_KING_SIDE);
            rights.remove(CastlingRight.BLACK_QUEEN_SIDE);
        }

        revokeCornerRook(rights, move.from());
        revokeCornerRook(rights, move.to());
        return rights;
    }

    private static void revokeCornerRook(EnumSet<CastlingRight> rights, Square sq) {
        if (sq.equals(Square.of("a1"))) rights.remove(CastlingRight.WHITE_QUEEN_SIDE);
        if (sq.equals(Square.of("h1"))) rights.remove(CastlingRight.WHITE_KING_SIDE);
        if (sq.equals(Square.of("a8"))) rights.remove(CastlingRight.BLACK_QUEEN_SIDE);
        if (sq.equals(Square.of("h8"))) rights.remove(CastlingRight.BLACK_KING_SIDE);
    }
}
