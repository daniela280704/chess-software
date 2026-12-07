package software.ulpgc.chess.backend.architecture.exceptions;

public class ValidationException extends DomainException {
    public ValidationException(String message) {
        super("VALIDATION_ERROR", message);
    }
}
