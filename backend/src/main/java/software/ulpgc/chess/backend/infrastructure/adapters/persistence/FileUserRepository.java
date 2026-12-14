package software.ulpgc.chess.backend.infrastructure.adapters.persistence;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import software.ulpgc.chess.backend.architecture.model.UserAccount;
import software.ulpgc.chess.backend.architecture.ports.UserRepository;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Adaptador de persistencia en fichero JSON para cuentas de usuario (modo --storage=file).
 */
public class FileUserRepository implements UserRepository {

    private record PersistedUser(
            String username,
            String passwordHash,
            String salt,
            String recoveryHash,
            String recoverySalt,
            String createdAt
    ) {}

    private static final Type LIST_TYPE = new TypeToken<List<PersistedUser>>() {}.getType();

    private final Path usersFile;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public FileUserRepository(Path usersFile) {
        this.usersFile = usersFile;
        try {
            if (usersFile.getParent() != null) {
                Files.createDirectories(usersFile.getParent());
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo crear el directorio para usuarios", e);
        }
    }

    @Override
    public synchronized void save(UserAccount account) {
        Map<String, PersistedUser> map = loadMap();
        map.put(account.username().toLowerCase(Locale.ROOT), new PersistedUser(
                account.username(),
                account.passwordHash(),
                account.salt(),
                account.recoveryHash(),
                account.recoverySalt(),
                account.createdAt().toString()
        ));
        writeMap(map);
    }

    @Override
    public synchronized Optional<UserAccount> findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        PersistedUser u = loadMap().get(username.trim().toLowerCase(Locale.ROOT));
        return u == null ? Optional.empty() : Optional.of(toDomain(u));
    }

    @Override
    public synchronized List<UserAccount> findAll() {
        return loadMap().values().stream().map(this::toDomain).toList();
    }

    private UserAccount toDomain(PersistedUser u) {
        return new UserAccount(
                u.username(),
                u.passwordHash(),
                u.salt(),
                u.recoveryHash(),
                u.recoverySalt(),
                Instant.parse(u.createdAt())
        );
    }

    private Map<String, PersistedUser> loadMap() {
        Map<String, PersistedUser> map = new LinkedHashMap<>();
        if (!Files.exists(usersFile)) {
            return map;
        }
        try {
            String raw = Files.readString(usersFile, StandardCharsets.UTF_8);
            List<PersistedUser> list = gson.fromJson(raw, LIST_TYPE);
            if (list != null) {
                for (PersistedUser u : list) {
                    map.put(u.username().toLowerCase(Locale.ROOT), u);
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Error leyendo fichero de usuarios", e);
        }
        return map;
    }

    private void writeMap(Map<String, PersistedUser> map) {
        try {
            Files.writeString(usersFile, gson.toJson(new ArrayList<>(map.values())), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Error guardando fichero de usuarios", e);
        }
    }
}
