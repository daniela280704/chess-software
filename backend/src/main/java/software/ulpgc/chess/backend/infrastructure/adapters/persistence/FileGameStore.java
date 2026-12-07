package software.ulpgc.chess.backend.infrastructure.adapters.persistence;

import software.ulpgc.chess.backend.architecture.ports.GameStore;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Evolución del FileGameStore de la asignatura: almacena cada sala/partida como JSON
 * en disco local creando directorios de forma segura y portable.
 */
public class FileGameStore implements GameStore {

    private final Path root;

    public FileGameStore(Path root) {
        this.root = root;
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo inicializar el directorio de almacenamiento: " + root, e);
        }
    }

    @Override
    public Optional<String> load(String id) {
        Path file = toFile(id);
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Files.readString(file, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new RuntimeException("Error leyendo la sala " + id, e);
        }
    }

    @Override
    public void save(String id, String data) {
        Path file = toFile(id);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, data, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Error guardando la sala " + id, e);
        }
    }

    @Override
    public List<String> listIds() {
        if (!Files.exists(root)) {
            return List.of();
        }
        try (Stream<Path> walk = Files.walk(root)) {
            return walk.filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(".json"))
                    .map(name -> name.substring(0, name.length() - 5))
                    .toList();
        } catch (IOException e) {
            throw new RuntimeException("Error listando salas en disco", e);
        }
    }

    private Path toFile(String id) {
        String prefix = id.length() >= 3 ? id.substring(0, 3) : "misc";
        return root.resolve(prefix).resolve(id + ".json");
    }
}
