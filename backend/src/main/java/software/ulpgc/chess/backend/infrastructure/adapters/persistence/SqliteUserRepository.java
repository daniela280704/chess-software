package software.ulpgc.chess.backend.infrastructure.adapters.persistence;

import software.ulpgc.chess.backend.architecture.model.UserAccount;
import software.ulpgc.chess.backend.architecture.ports.UserRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Adaptador SQLite que persiste cuentas de usuario (username, hashes PBKDF2 y salts).
 */
public class SqliteUserRepository implements UserRepository {

    private final String jdbcUrl;

    public SqliteUserRepository(Path databaseFile) {
        try {
            if (databaseFile.getParent() != null) {
                Files.createDirectories(databaseFile.getParent());
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo crear el directorio de base de datos", e);
        }
        this.jdbcUrl = "jdbc:sqlite:" + databaseFile.toAbsolutePath();
        initializeSchema();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(jdbcUrl);
    }

    private void initializeSchema() {
        try (Connection conn = connect(); Statement st = conn.createStatement()) {
            st.execute("""
                    CREATE TABLE IF NOT EXISTS users (
                        username TEXT PRIMARY KEY,
                        password_hash TEXT NOT NULL,
                        salt TEXT NOT NULL,
                        recovery_hash TEXT,
                        recovery_salt TEXT,
                        created_at TEXT NOT NULL
                    )
                    """);
            migrateColumnIfMissing(st, "ALTER TABLE users ADD COLUMN recovery_hash TEXT");
            migrateColumnIfMissing(st, "ALTER TABLE users ADD COLUMN recovery_salt TEXT");
        } catch (SQLException e) {
            throw new RuntimeException("Error inicializando tabla users en SQLite", e);
        }
    }

    private void migrateColumnIfMissing(Statement st, String ddl) {
        try {
            st.execute(ddl);
        } catch (SQLException ignored) {
        }
    }

    @Override
    public synchronized void save(UserAccount account) {
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement("""
                     INSERT INTO users (username, password_hash, salt, recovery_hash, recovery_salt, created_at)
                     VALUES (?, ?, ?, ?, ?, ?)
                     ON CONFLICT(username) DO UPDATE SET
                         password_hash = excluded.password_hash,
                         salt = excluded.salt,
                         recovery_hash = excluded.recovery_hash,
                         recovery_salt = excluded.recovery_salt
                     """)) {
            ps.setString(1, account.username());
            ps.setString(2, account.passwordHash());
            ps.setString(3, account.salt());
            ps.setString(4, account.recoveryHash());
            ps.setString(5, account.recoverySalt());
            ps.setString(6, account.createdAt().toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error guardando cuenta de usuario en SQLite", e);
        }
    }

    @Override
    public synchronized Optional<UserAccount> findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM users WHERE LOWER(username) = LOWER(?)")) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(hydrate(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error consultando cuenta de usuario en SQLite", e);
        }
        return Optional.empty();
    }

    @Override
    public synchronized List<UserAccount> findAll() {
        List<UserAccount> result = new ArrayList<>();
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM users ORDER BY created_at ASC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(hydrate(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error listando cuentas en SQLite", e);
        }
        return result;
    }

    private UserAccount hydrate(ResultSet rs) throws SQLException {
        return new UserAccount(
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("salt"),
                rs.getString("recovery_hash"),
                rs.getString("recovery_salt"),
                Instant.parse(rs.getString("created_at"))
        );
    }
}
