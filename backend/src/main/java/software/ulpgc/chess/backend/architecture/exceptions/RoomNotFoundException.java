package software.ulpgc.chess.backend.architecture.exceptions;

public class RoomNotFoundException extends DomainException {
    public RoomNotFoundException(String identifier) {
        super("ROOM_NOT_FOUND", "No se encontró ninguna sala con identificador o código: " + identifier);
    }
}
