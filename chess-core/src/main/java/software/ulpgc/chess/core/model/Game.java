package software.ulpgc.chess.core.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Representa una partida de ajedrez como una secuencia inmutable de movimientos
 * a partir de la posición inicial. Implementa {@link Iterable} (Patrón Iterator)
 * para recorrer todas las posiciones reconstruidas paso a paso sin exponer
 * la representación interna.
 */
public class Game implements Iterable<Position> {

    private final List<Move> moves;
    private GameStatus status;
    private String winner;

    public Game() {
        this(List.of(), GameStatus.WAITING, null);
    }

    public Game(List<Move> moves, GameStatus status, String winner) {
        this.moves = new ArrayList<>(moves == null ? List.of() : moves);
        this.status = status == null ? GameStatus.WAITING : status;
        this.winner = winner;
    }

    public List<Move> moves() {
        return Collections.unmodifiableList(moves);
    }

    public GameStatus status() {
        return status;
    }

    public void setStatus(GameStatus status) {
        this.status = status;
    }

    public String winner() {
        return winner;
    }

    public void setWinner(String winner) {
        this.winner = winner;
    }

    public void appendMove(Move move) {
        this.moves.add(move);
    }

    public Position currentPosition() {
        Position pos = Position.initial();
        for (Move move : moves) {
            pos = pos.apply(move);
        }
        return pos;
    }

    public List<Position> allPositions() {
        List<Position> positions = new ArrayList<>();
        for (Position pos : this) {
            positions.add(pos);
        }
        return Collections.unmodifiableList(positions);
    }

    @Override
    public Iterator<Position> iterator() {
        return new PositionIterator();
    }

    /**
     * Clase interna de objeto (no static) que implementa el Patrón Iterator
     * accediendo directamente a la lista privada de movimientos de la partida.
     */
    private class PositionIterator implements Iterator<Position> {
        private int index = 0;
        private Position current = Position.initial();

        @Override
        public boolean hasNext() {
            return index <= moves.size();
        }

        @Override
        public Position next() {
            if (!hasNext()) {
                throw new NoSuchElementException("No hay más posiciones en la partida");
            }
            Position result = current;
            if (index < moves.size()) {
                current = current.apply(moves.get(index));
            }
            index++;
            return result;
        }
    }
}
