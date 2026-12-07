package software.ulpgc.chess.backend.infrastructure.adapters.persistence;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.core.model.Room;

import java.util.List;
import java.util.Optional;

/**
 * Patrón Decorator aplicado al puerto {@link RoomRepository}:
 * añade trazabilidad y auditoría de persistencia respetando SRP, OCP y composición
 * sin modificar el adaptador subyacente (SQLite o ficheros).
 */
public class LoggingRoomRepositoryDecorator implements RoomRepository {

    private static final Logger log = LoggerFactory.getLogger(LoggingRoomRepositoryDecorator.class);
    private final RoomRepository delegate;

    public LoggingRoomRepositoryDecorator(RoomRepository delegate) {
        this.delegate = delegate;
    }

    @Override
    public void save(Room room) {
        log.info("[AUDIT] Guardando sala id={} code={} estado={} jugadas={}",
                room.id(), room.code(), room.game().status(), room.game().moves().size());
        delegate.save(room);
    }

    @Override
    public Optional<Room> findById(String id) {
        return delegate.findById(id);
    }

    @Override
    public Optional<Room> findByCode(String code) {
        return delegate.findByCode(code);
    }

    @Override
    public List<Room> findAll() {
        return delegate.findAll();
    }
}
