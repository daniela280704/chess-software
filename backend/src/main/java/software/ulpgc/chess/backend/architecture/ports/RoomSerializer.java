package software.ulpgc.chess.backend.architecture.ports;

import software.ulpgc.chess.core.model.Room;

/**
 * Puerto de serialización/deserialización de salas (evolución de GameDeserializer).
 */
public interface RoomSerializer {
    String serialize(Room room);

    Room deserialize(String data);
}
