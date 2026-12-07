package software.ulpgc.chess.backend.infrastructure.config;

import java.nio.file.Path;

/**
 * Configuración del backend cargada desde variables de entorno o argumentos CLI.
 * Evita rutas absolutas fijas de máquina local y credenciales hardcodeadas.
 */
public record BackendConfig(int port, String storageType, Path dataDir) {

    public static final int DEFAULT_PORT = 8080;
    public static final String DEFAULT_STORAGE = "sqlite";
    public static final String DEFAULT_DATA_DIR = "data";

    public static BackendConfig fromArgsAndEnv(String[] args) {
        int port = parsePort(System.getenv("CHESS_PORT"), DEFAULT_PORT);
        String storage = envOrDefault("CHESS_STORAGE", DEFAULT_STORAGE);
        String dataDirStr = envOrDefault("CHESS_DATA_DIR", DEFAULT_DATA_DIR);

        if (args != null) {
            for (String arg : args) {
                if (arg.startsWith("--port=")) {
                    port = parsePort(arg.substring("--port=".length()), port);
                } else if (arg.startsWith("--storage=")) {
                    storage = arg.substring("--storage=".length()).trim().toLowerCase();
                } else if (arg.startsWith("--data-dir=")) {
                    dataDirStr = arg.substring("--data-dir=".length()).trim();
                }
            }
        }
        return new BackendConfig(port, storage, Path.of(dataDirStr));
    }

    public Path sqliteFile() {
        return dataDir.resolve("chess.db");
    }

    public Path fileStoreDir() {
        return dataDir.resolve("rooms");
    }

    private static int parsePort(String raw, int fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String envOrDefault(String key, String fallback) {
        String value = System.getenv(key);
        return (value == null || value.isBlank()) ? fallback : value.trim().toLowerCase();
    }
}
