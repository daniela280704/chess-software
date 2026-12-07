package software.ulpgc.chess.backend;

import software.ulpgc.chess.backend.architecture.ports.RoomEventPublisher;
import software.ulpgc.chess.core.model.Room;

import java.util.ArrayList;
import java.util.List;

/**
 * Doble de prueba (Spy) que sustituye al adaptador WebSocket para verificar
 * eventos publicados por los casos de uso de forma determinista.
 */
public class RecordingEventPublisher implements RoomEventPublisher {

    public record PublishedEvent(String type, String roomId) {}

    private final List<PublishedEvent> events = new ArrayList<>();

    @Override
    public void publish(String eventType, Room room) {
        events.add(new PublishedEvent(eventType, room.id()));
    }

    public List<PublishedEvent> events() {
        return List.copyOf(events);
    }
}
