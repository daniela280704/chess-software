package software.ulpgc.chess.core.model.board;

import java.util.Objects;

public record Square(File file, Rank rank) {

    public Square {
        Objects.requireNonNull(file, "La columna no puede ser nula");
        Objects.requireNonNull(rank, "La fila no puede ser nula");
    }

    public static Square of(String value) {
        if (value == null || value.length() != 2) {
            throw new IllegalArgumentException("Casilla inválida: " + value);
        }
        return new Square(File.of(value.charAt(0)), Rank.of(value.charAt(1)));
    }

    public static Square of(File file, Rank rank) {
        return new Square(file, rank);
    }

    public static Square of(int fileIndex, int rankIndex) {
        if (fileIndex < 0 || fileIndex > 7 || rankIndex < 0 || rankIndex > 7) {
            throw new IllegalArgumentException("Índices de casilla fuera de rango: " + fileIndex + "," + rankIndex);
        }
        return new Square(File.values()[fileIndex], Rank.values()[rankIndex]);
    }

    public String value() {
        return "" + file.symbol() + rank.symbol();
    }

    public int fileIndex() {
        return file.ordinal();
    }

    public int rankIndex() {
        return rank.ordinal();
    }

    public boolean isLastRank() {
        return rankIndex() == 0 || rankIndex() == 7;
    }

    public Square towards(Square to) {
        if (this.equals(to)) {
            return this;
        }
        int fileStep = Integer.compare(to.fileIndex(), this.fileIndex());
        int rankStep = Integer.compare(to.rankIndex(), this.rankIndex());
        return Square.of(this.fileIndex() + fileStep, this.rankIndex() + rankStep);
    }

    @Override
    public String toString() {
        return value();
    }
}
