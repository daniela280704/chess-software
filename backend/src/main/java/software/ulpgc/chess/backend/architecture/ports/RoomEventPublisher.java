package software.ulpgc.chess.backend.architecture.ports;

import software.ulpgc.chess.core.model.Room;

/**
 * Puerto de salida basado en el patrón Observer para publicar eventos de sala
 * sin acoplar los casos de uso a WebSocket u otra tecnología de transporte.
 */
public interface RoomEventPublisher {
    void publish(String eventType, Room room);
}
