package software.ulpgc.chess.backend.architecture.ports;

import software.ulpgc.chess.core.model.Room;

/**
 * Output port based on the Observer pattern to publish room events
 * without coupling use cases to WebSocket or any other transport technology.
 */
public interface RoomEventPublisher {
    void publish(String eventType, Room room);
}
