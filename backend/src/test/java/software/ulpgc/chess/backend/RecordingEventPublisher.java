package software.ulpgc.chess.backend;

import software.ulpgc.chess.backend.architecture.ports.RoomEventPublisher;
import software.ulpgc.chess.core.model.Room;

import java.util.ArrayList;
import java.util.List;

/**
 * Test double (Spy) that replaces the WebSocket adapter to deterministically verify
 * events published by use cases.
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
