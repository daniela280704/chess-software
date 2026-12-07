package software.ulpgc.chess.core.model.board;

import java.util.Arrays;

public enum Rank {
    One('1'), Two('2'), Three('3'), Four('4'), Five('5'), Six('6'), Seven('7'), Eight('8');

    private final char symbol;

    Rank(char symbol) {
        this.symbol = symbol;
    }

    public char symbol() {
        return symbol;
    }

    public static Rank of(char value) {
        return Arrays.stream(Rank.values())
                .filter(r -> r.symbol == value)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Fila inválida: " + value));
    }
}
