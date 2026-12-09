package software.ulpgc.chess.backend.architecture.exceptions;

public class UserAlreadyExistsException extends DomainException {
    public UserAlreadyExistsException(String username) {
        super("USER_ALREADY_EXISTS", "Ya existe una cuenta registrada con el nombre '" + username + "'");
    }
}
