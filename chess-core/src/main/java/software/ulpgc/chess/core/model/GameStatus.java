package software.ulpgc.chess.core.model;

public enum GameStatus {
    WAITING,
    IN_PROGRESS,
    CHECK,
    CHECKMATE,
    STALEMATE,
    RESIGNED,
    DRAW;

    public boolean isFinished() {
        return this == CHECKMATE || this == STALEMATE || this == RESIGNED || this == DRAW;
    }
}
