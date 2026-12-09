package software.ulpgc.chess.core.model;

public enum GameStatus {
    WAITING,
    IN_PROGRESS,
    CHECK,
    CHECKMATE,
    STALEMATE,
    RESIGNED,
    DRAW,
    TIMEOUT,
    ABANDONED;

    public boolean isFinished() {
        return this == CHECKMATE
                || this == STALEMATE
                || this == RESIGNED
                || this == DRAW
                || this == TIMEOUT
                || this == ABANDONED;
    }

    public boolean isActive() {
        return this == IN_PROGRESS || this == CHECK;
    }
}
