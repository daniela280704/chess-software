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
 * Evolution of the course's FileGameStore: stores each room/game as JSON
 * on local disk, creating directories safely and portably.
 */
public class FileGameStore implements GameStore {

    private final Path root;

    public FileGameStore(Path root) {
        this.root = root;
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to initialize storage directory: " + root, e);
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
            throw new RuntimeException("Error reading room " + id, e);
        }
    }

    @Override
    public void save(String id, String data) {
        Path file = toFile(id);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, data, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Error saving room " + id, e);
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
            throw new RuntimeException("Error listing rooms on disk", e);
        }
    }

    private Path toFile(String id) {
        String prefix = id.length() >= 3 ? id.substring(0, 3) : "misc";
        return root.resolve(prefix).resolve(id + ".json");
    }
}
