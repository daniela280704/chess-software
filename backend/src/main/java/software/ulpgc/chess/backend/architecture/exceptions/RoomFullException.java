package software.ulpgc.chess.backend.architecture.exceptions;

public class RoomFullException extends DomainException {
    public RoomFullException(String roomCode) {
        super("ROOM_FULL", "Room " + roomCode + " already has two players. You can join as a spectator.");
    }
}
