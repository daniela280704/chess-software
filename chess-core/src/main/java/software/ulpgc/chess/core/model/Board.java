package software.ulpgc.chess.core.model;

import software.ulpgc.chess.core.model.board.Color;
import software.ulpgc.chess.core.model.board.Piece;
import software.ulpgc.chess.core.model.board.Square;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static software.ulpgc.chess.core.model.board.Piece.*;

public record Board(Map<Square, Piece> pieces) {

    public Board {
        pieces = Map.copyOf(pieces);
    }

    public static Board startingPosition() {
        return new Board(Map.ofEntries(
                Map.entry(Square.of("a1"), WhiteRook),
                Map.entry(Square.of("b1"), WhiteKnight),
                Map.entry(Square.of("c1"), WhiteBishop),
                Map.entry(Square.of("d1"), WhiteQueen),
                Map.entry(Square.of("e1"), WhiteKing),
                Map.entry(Square.of("f1"), WhiteBishop),
                Map.entry(Square.of("g1"), WhiteKnight),
                Map.entry(Square.of("h1"), WhiteRook),
                Map.entry(Square.of("a2"), WhitePawn),
                Map.entry(Square.of("b2"), WhitePawn),
                Map.entry(Square.of("c2"), WhitePawn),
                Map.entry(Square.of("d2"), WhitePawn),
                Map.entry(Square.of("e2"), WhitePawn),
                Map.entry(Square.of("f2"), WhitePawn),
                Map.entry(Square.of("g2"), WhitePawn),
                Map.entry(Square.of("h2"), WhitePawn),
                Map.entry(Square.of("a7"), BlackPawn),
                Map.entry(Square.of("b7"), BlackPawn),
                Map.entry(Square.of("c7"), BlackPawn),
                Map.entry(Square.of("d7"), BlackPawn),
                Map.entry(Square.of("e7"), BlackPawn),
                Map.entry(Square.of("f7"), BlackPawn),
                Map.entry(Square.of("g7"), BlackPawn),
                Map.entry(Square.of("h7"), BlackPawn),
                Map.entry(Square.of("a8"), BlackRook),
                Map.entry(Square.of("b8"), BlackKnight),
                Map.entry(Square.of("c8"), BlackBishop),
                Map.entry(Square.of("d8"), BlackQueen),
                Map.entry(Square.of("e8"), BlackKing),
                Map.entry(Square.of("f8"), BlackBishop),
                Map.entry(Square.of("g8"), BlackKnight),
                Map.entry(Square.of("h8"), BlackRook)
        ));
    }

    public Optional<Piece> pieceAt(Square square) {
        return Optional.ofNullable(pieces.get(square));
    }

    public Optional<Square> find(Piece piece) {
        return pieces.entrySet().stream()
                .filter(entry -> entry.getValue() == piece)
                .map(Map.Entry::getKey)
                .findFirst();
    }

    public Optional<Square> findKing(Color color) {
        return find(color == Color.White ? WhiteKing : BlackKing);
    }

    public Board next(Square from, Square to) {
        Piece moving = pieceAt(from)
                .orElseThrow(() -> new IllegalArgumentException("There is no piece on " + from));
        return next(from, to, moving);
    }

    public Board next(Square from, Square to, Piece piece) {
        Map<Square, Piece> updated = new HashMap<>(this.pieces);
        updated.remove(from);
        updated.put(to, piece);
        return new Board(updated);
    }

    public boolean isPathClear(Square from, Square to) {
        if (from.equals(to)) {
            return true;
        }
        Square next = from.towards(to);
        return next.equals(to) || (pieceAt(next).isEmpty() && isPathClear(next, to));
    }

    public Board with(Square square, Piece piece) {
        Map<Square, Piece> updated = new HashMap<>(this.pieces);
        updated.put(square, piece);
        return new Board(updated);
    }

    public Board without(Square square) {
        Map<Square, Piece> updated = new HashMap<>(this.pieces);
        updated.remove(square);
        return new Board(updated);
    }

    public Map<String, String> toSymbolMap() {
        Map<String, String> map = new HashMap<>();
        pieces.forEach((sq, piece) -> map.put(sq.value(), String.valueOf(piece.symbol())));
        return map;
    }

    public static Board fromSymbolMap(Map<String, String> symbolMap) {
        Map<Square, Piece> map = new HashMap<>();
        if (symbolMap != null) {
            symbolMap.forEach((sq, sym) -> {
                if (sym != null && !sym.isEmpty()) {
                    map.put(Square.of(sq), Piece.of(sym.charAt(0)));
                }
            });
        }
        return new Board(map);
    }
}
