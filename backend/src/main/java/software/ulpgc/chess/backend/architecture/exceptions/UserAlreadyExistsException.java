package software.ulpgc.chess.backend.architecture.exceptions;

public class UserAlreadyExistsException extends DomainException {
    public UserAlreadyExistsException(String username) {
        super("USER_ALREADY_EXISTS", "An account with username '" + username + "' is already registered");
    }
}
