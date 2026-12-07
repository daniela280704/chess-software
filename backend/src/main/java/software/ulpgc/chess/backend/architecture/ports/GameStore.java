package software.ulpgc.chess.backend.architecture.ports;

import java.util.List;
import java.util.Optional;

/**
 * Puerto de almacenamiento de documentos serializados (evolución de GameStore).
 */
public interface GameStore {
    Optional<String> load(String id);

    void save(String id, String data);

    List<String> listIds();
}
