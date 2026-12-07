package software.ulpgc.chess.backend.architecture.exceptions;

public class InvalidMoveException extends DomainException {
    public InvalidMoveException(String reason) {
        super("INVALID_MOVE", reason);
    }
}
