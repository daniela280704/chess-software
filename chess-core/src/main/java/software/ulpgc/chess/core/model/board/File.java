package software.ulpgc.chess.core.model.board;

import java.util.Arrays;

public enum File {
    A('a'), B('b'), C('c'), D('d'), E('e'), F('f'), G('g'), H('h');

    private final char symbol;

    File(char symbol) {
        this.symbol = symbol;
    }

    public char symbol() {
        return symbol;
    }

    public static File of(char value) {
        char normalized = Character.toLowerCase(value);
        return Arrays.stream(File.values())
                .filter(f -> f.symbol == normalized)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Columna inválida: " + value));
    }
}
