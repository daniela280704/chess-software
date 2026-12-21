package software.ulpgc.chess.backend.architecture.exceptions;

public class RoomNotFoundException extends DomainException {
    public RoomNotFoundException(String identifier) {
        super("ROOM_NOT_FOUND", "No room found with id or code: " + identifier);
    }
}
