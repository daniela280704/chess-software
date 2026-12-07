package software.ulpgc.chess.backend.architecture.ports;

import software.ulpgc.chess.core.model.Room;

import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida para la persistencia de salas, partidas, usuarios, movimientos y chat.
 * Aplica DIP: los casos de uso dependen únicamente de esta abstracción.
 */
public interface RoomRepository {
    void save(Room room);

    Optional<Room> findById(String id);

    Optional<Room> findByCode(String code);

    List<Room> findAll();
}
