package software.ulpgc.chess.core.model.board;

public enum Piece {
    WhitePawn('P', 1, "♙"),
    WhiteKnight('N', 3, "♘"),
    WhiteBishop('B', 3, "♗"),
    WhiteRook('R', 5, "♖"),
    WhiteQueen('Q', 9, "♕"),
    WhiteKing('K', 0, "♔"),
    BlackPawn('p', 1, "♟"),
    BlackKnight('n', 3, "♞"),
    BlackBishop('b', 3, "♝"),
    BlackRook('r', 5, "♜"),
    BlackQueen('q', 9, "♛"),
    BlackKing('k', 0, "♚");

    private final char symbol;
    private final int materialValue;
    private final String unicode;

    Piece(char symbol, int materialValue, String unicode) {
        this.symbol = symbol;
        this.materialValue = materialValue;
        this.unicode = unicode;
    }

    public char symbol() {
        return symbol;
    }

    public int materialValue() {
        return materialValue;
    }

    public String unicode() {
        return unicode;
    }

    public static Piece of(char symbol) {
        for (Piece piece : values()) {
            if (piece.symbol == symbol) {
                return piece;
            }
        }
        throw new IllegalArgumentException("Símbolo de pieza inválido: " + symbol);
    }

    public static Piece of(Color color, char symbol) {
        return of(color == Color.White ? Character.toUpperCase(symbol) : Character.toLowerCase(symbol));
    }

    public Color color() {
        return isWhite() ? Color.White : Color.Black;
    }

    public boolean isWhite() {
        return this.ordinal() <= WhiteKing.ordinal();
    }

    public boolean isBlack() {
        return !isWhite();
    }

    public boolean isPawn() {
        return this == WhitePawn || this == BlackPawn;
    }

    public boolean isKnight() {
        return this == WhiteKnight || this == BlackKnight;
    }

    public boolean isBishop() {
        return this == WhiteBishop || this == BlackBishop;
    }

    public boolean isRook() {
        return this == WhiteRook || this == BlackRook;
    }

    public boolean isQueen() {
        return this == WhiteQueen || this == BlackQueen;
    }

    public boolean isKing() {
        return this == WhiteKing || this == BlackKing;
    }
}
