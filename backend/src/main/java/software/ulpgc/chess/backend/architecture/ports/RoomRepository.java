package software.ulpgc.chess.backend.architecture.ports;

import software.ulpgc.chess.core.model.Room;

import java.util.List;
import java.util.Optional;

/**
 * Output port for persisting rooms, games, users, moves, and chat messages.
 * Applies DIP: use cases depend solely on this abstraction.
 */
public interface RoomRepository {
    void save(Room room);

    Optional<Room> findById(String id);

    Optional<Room> findByCode(String code);

    List<Room> findAll();
}
