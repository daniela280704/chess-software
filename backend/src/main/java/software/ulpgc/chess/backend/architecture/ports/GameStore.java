package software.ulpgc.chess.backend.architecture.ports;

import java.util.List;
import java.util.Optional;

/**
 * Storage port for serialized documents (evolution of GameStore).
 */
public interface GameStore {
    Optional<String> load(String id);

    void save(String id, String data);

    List<String> listIds();
}
