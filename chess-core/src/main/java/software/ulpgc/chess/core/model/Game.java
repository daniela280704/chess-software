package software.ulpgc.chess.core.model;

import software.ulpgc.chess.core.model.board.Color;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Representa una partida de ajedrez como una secuencia inmutable de movimientos
 * a partir de la posición inicial, incluyendo control de tiempo (reloj),
 * ofertas de tablas y motivo de finalización.
 * Implementa {@link Iterable} (Patrón Iterator) para recorrer todas las posiciones
 * reconstruidas paso a paso sin exponer la representación interna.
 */
public class Game implements Iterable<Position> {

    public static final long DEFAULT_INITIAL_TIME_SECONDS = 600; // 10 minutos
    public static final long DEFAULT_INCREMENT_SECONDS = 0;

    private final List<Move> moves;
    private GameStatus status;
    private String winner;
    private String resultReason;
    private String drawOfferedBy;

    private final long initialTimeSeconds;
    private final long incrementSeconds;
    private long whiteTimeMillis;
    private long blackTimeMillis;
    private Instant lastTurnStartedAt;

    public Game() {
        this(List.of(), GameStatus.WAITING, null, null, null,
                DEFAULT_INITIAL_TIME_SECONDS, DEFAULT_INCREMENT_SECONDS,
                DEFAULT_INITIAL_TIME_SECONDS * 1000L, DEFAULT_INITIAL_TIME_SECONDS * 1000L, null);
    }

    public Game(long initialTimeSeconds, long incrementSeconds) {
        this(List.of(), GameStatus.WAITING, null, null, null,
                Math.max(0L, initialTimeSeconds), Math.max(0L, incrementSeconds),
                Math.max(0L, initialTimeSeconds) * 1000L, Math.max(0L, initialTimeSeconds) * 1000L, null);
    }

    public Game(List<Move> moves, GameStatus status, String winner) {
        this(moves, status, winner, null, null,
                DEFAULT_INITIAL_TIME_SECONDS, DEFAULT_INCREMENT_SECONDS,
                DEFAULT_INITIAL_TIME_SECONDS * 1000L, DEFAULT_INITIAL_TIME_SECONDS * 1000L, null);
    }

    public Game(
            List<Move> moves,
            GameStatus status,
            String winner,
            String resultReason,
            String drawOfferedBy,
            long initialTimeSeconds,
            long incrementSeconds,
            long whiteTimeMillis,
            long blackTimeMillis,
            Instant lastTurnStartedAt
    ) {
        this.moves = new ArrayList<>(moves == null ? List.of() : moves);
        this.status = status == null ? GameStatus.WAITING : status;
        this.winner = winner;
        this.resultReason = resultReason;
        this.drawOfferedBy = (drawOfferedBy == null || drawOfferedBy.isBlank()) ? null : drawOfferedBy.trim();
        this.initialTimeSeconds = Math.max(0L, initialTimeSeconds);
        this.incrementSeconds = Math.max(0L, incrementSeconds);
        this.whiteTimeMillis = Math.max(0L, whiteTimeMillis);
        this.blackTimeMillis = Math.max(0L, blackTimeMillis);
        this.lastTurnStartedAt = lastTurnStartedAt;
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

    public String resultReason() {
        return resultReason;
    }

    public void setResultReason(String resultReason) {
        this.resultReason = resultReason;
    }

    public String drawOfferedBy() {
        return drawOfferedBy;
    }

    public void offerDraw(String username) {
        this.drawOfferedBy = (username == null || username.isBlank()) ? null : username.trim();
    }

    public void clearDrawOffer() {
        this.drawOfferedBy = null;
    }

    public boolean hasClock() {
        return initialTimeSeconds > 0;
    }

    public long initialTimeSeconds() {
        return initialTimeSeconds;
    }

    public long incrementSeconds() {
        return incrementSeconds;
    }

    public long whiteTimeMillis() {
        return whiteTimeMillis;
    }

    public long blackTimeMillis() {
        return blackTimeMillis;
    }

    public Instant lastTurnStartedAt() {
        return lastTurnStartedAt;
    }

    public void startClockIfNeeded(Instant now) {
        if (hasClock() && lastTurnStartedAt == null) {
            this.lastTurnStartedAt = now != null ? now : Instant.now();
        }
    }

    public long effectiveRemainingMillis(Color color, Instant now) {
        if (!hasClock()) {
            return -1L;
        }
        long base = color == Color.White ? whiteTimeMillis : blackTimeMillis;
        if (status.isActive() && lastTurnStartedAt != null && currentPosition().sideToMove() == color) {
            long elapsed = Math.max(0L, Duration.between(lastTurnStartedAt, now).toMillis());
            return Math.max(0L, base - elapsed);
        }
        return base;
    }

    public boolean isTimedOut(Color side, Instant now) {
        return hasClock() && status.isActive() && effectiveRemainingMillis(side, now) <= 0L;
    }

    /**
     * Descuenta el tiempo consumido por el jugador que mueve y aplica el incremento.
     *
     * @return {@code true} si el jugador ha agotado su tiempo (caída de bandera).
     */
    public boolean consumeTurnTime(Color mover, Instant now) {
        if (!hasClock()) {
            return false;
        }
        Instant ref = now != null ? now : Instant.now();
        if (lastTurnStartedAt == null) {
            lastTurnStartedAt = ref;
            return false;
        }
        long elapsed = Math.max(0L, Duration.between(lastTurnStartedAt, ref).toMillis());
        long remaining = (mover == Color.White ? whiteTimeMillis : blackTimeMillis) - elapsed;
        if (remaining <= 0L) {
            if (mover == Color.White) {
                whiteTimeMillis = 0L;
            } else {
                blackTimeMillis = 0L;
            }
            lastTurnStartedAt = ref;
            return true;
        }
        long updated = remaining + incrementSeconds * 1000L;
        if (mover == Color.White) {
            whiteTimeMillis = updated;
        } else {
            blackTimeMillis = updated;
        }
        lastTurnStartedAt = ref;
        return false;
    }

    public void markTimedOut(Color flaggedSide, String winnerUsername, Instant now) {
        if (flaggedSide == Color.White) {
            whiteTimeMillis = 0L;
        } else {
            blackTimeMillis = 0L;
        }
        this.status = GameStatus.TIMEOUT;
        this.winner = winnerUsername;
        this.resultReason = "Victoria por tiempo (caída de bandera)";
        this.drawOfferedBy = null;
        this.lastTurnStartedAt = now != null ? now : Instant.now();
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
