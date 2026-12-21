package software.ulpgc.chess.backend.architecture.ports;

import software.ulpgc.chess.core.model.Room;

/**
 * Room serialization/deserialization port (evolution of GameDeserializer).
 */
public interface RoomSerializer {
    String serialize(Room room);

    Room deserialize(String data);
}
