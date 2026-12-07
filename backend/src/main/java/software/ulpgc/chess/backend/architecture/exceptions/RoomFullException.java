package software.ulpgc.chess.backend.architecture.exceptions;

public class RoomFullException extends DomainException {
    public RoomFullException(String roomCode) {
        super("ROOM_FULL", "La sala " + roomCode + " ya tiene dos jugadores. Puedes unirte en modo espectador.");
    }
}
