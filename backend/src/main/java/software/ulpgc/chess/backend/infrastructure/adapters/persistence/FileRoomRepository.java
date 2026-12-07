package software.ulpgc.chess.backend.infrastructure.adapters.persistence;

import software.ulpgc.chess.backend.architecture.ports.GameStore;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.backend.architecture.ports.RoomSerializer;
import software.ulpgc.chess.core.model.Room;

import java.util.List;
import java.util.Optional;

/**
 * Adaptador de persistencia basado en ficheros JSON combinando {@link GameStore} y {@link RoomSerializer}.
 */
public class FileRoomRepository implements RoomRepository {

    private final GameStore store;
    private final RoomSerializer serializer;

    public FileRoomRepository(GameStore store, RoomSerializer serializer) {
        this.store = store;
        this.serializer = serializer;
    }

    @Override
    public synchronized void save(Room room) {
        store.save(room.id(), serializer.serialize(room));
    }

    @Override
    public synchronized Optional<Room> findById(String id) {
        return store.load(id).map(serializer::deserialize);
    }

    @Override
    public synchronized Optional<Room> findByCode(String code) {
        if (code == null || code.isBlank()) return Optional.empty();
        return findAll().stream()
                .filter(room -> room.code().equalsIgnoreCase(code.trim()))
                .findFirst();
    }

    @Override
    public synchronized List<Room> findAll() {
        return store.listIds().stream()
                .map(this::findById)
                .flatMap(Optional::stream)
                .toList();
    }
}
