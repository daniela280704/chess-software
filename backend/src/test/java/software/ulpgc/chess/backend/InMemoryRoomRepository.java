package software.ulpgc.chess.backend;

import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.core.model.Room;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Doble de prueba en memoria (Fake) que sustituye al adaptador de persistencia real
 * (SQLite o File) sin modificar ni una línea de los casos de uso.
 */
public class InMemoryRoomRepository implements RoomRepository {

    private final Map<String, Room> storage = new ConcurrentHashMap<>();

    @Override
    public void save(Room room) {
        storage.put(room.id(), room);
    }

    @Override
    public Optional<Room> findById(String id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public Optional<Room> findByCode(String code) {
        return storage.values().stream()
                .filter(r -> r.code().equalsIgnoreCase(code))
                .findFirst();
    }

    @Override
    public List<Room> findAll() {
        return new ArrayList<>(storage.values());
    }
}
