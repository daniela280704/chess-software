package software.ulpgc.chess.backend.infrastructure.config;

import java.nio.file.Path;

/**
 * Configuración del backend cargada desde variables de entorno o argumentos CLI.
 * Evita rutas absolutas fijas de máquina local y credenciales hardcodeadas.
 */
public record BackendConfig(
        int port,
        String storageType,
        Path dataDir,
        long disconnectTimeoutSeconds,
        boolean authRequired
) {

    public static final int DEFAULT_PORT = 8080;
    public static final String DEFAULT_STORAGE = "sqlite";
    public static final String DEFAULT_DATA_DIR = "data";
    public static final long DEFAULT_DISCONNECT_TIMEOUT_SECONDS = 60;
    public static final boolean DEFAULT_AUTH_REQUIRED = false;

    public BackendConfig(int port, String storageType, Path dataDir) {
        this(port, storageType, dataDir, DEFAULT_DISCONNECT_TIMEOUT_SECONDS, DEFAULT_AUTH_REQUIRED);
    }

    public static BackendConfig fromArgsAndEnv(String[] args) {
        int port = parseInt(System.getenv("CHESS_PORT"), DEFAULT_PORT);
        String storage = envOrDefault("CHESS_STORAGE", DEFAULT_STORAGE).toLowerCase();
        String dataDirStr = envOrDefault("CHESS_DATA_DIR", DEFAULT_DATA_DIR);
        long disconnectTimeout = parseLong(System.getenv("CHESS_DISCONNECT_TIMEOUT"), DEFAULT_DISCONNECT_TIMEOUT_SECONDS);
        boolean authRequired = parseBoolean(System.getenv("CHESS_AUTH_REQUIRED"), DEFAULT_AUTH_REQUIRED);

        if (args != null) {
            for (String arg : args) {
                if (arg.startsWith("--port=")) {
                    port = parseInt(arg.substring("--port=".length()), port);
                } else if (arg.startsWith("--storage=")) {
                    storage = arg.substring("--storage=".length()).trim().toLowerCase();
                } else if (arg.startsWith("--data-dir=")) {
                    dataDirStr = arg.substring("--data-dir=".length()).trim();
                } else if (arg.startsWith("--disconnect-timeout=")) {
                    disconnectTimeout = parseLong(arg.substring("--disconnect-timeout=".length()), disconnectTimeout);
                } else if (arg.startsWith("--auth-required=")) {
                    authRequired = parseBoolean(arg.substring("--auth-required=".length()), authRequired);
                }
            }
        }
        return new BackendConfig(port, storage, Path.of(dataDirStr), Math.max(1L, disconnectTimeout), authRequired);
    }

    public Path sqliteFile() {
        return dataDir.resolve("chess.db");
    }

    public Path fileStoreDir() {
        return dataDir.resolve("rooms");
    }

    public Path usersJsonFile() {
        return dataDir.resolve("users.json");
    }

    private static int parseInt(String raw, int fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static long parseLong(String raw, long fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static boolean parseBoolean(String raw, boolean fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        return Boolean.parseBoolean(raw.trim());
    }

    private static String envOrDefault(String key, String fallback) {
        String value = System.getenv(key);
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }
}
