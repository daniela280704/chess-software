package software.ulpgc.chess.frontend.infrastructure.config;

/**
 * Frontend configuration loaded from environment variables or CLI arguments.
 */
public record FrontendConfig(String serverUrl, String username) {

    public static final String DEFAULT_SERVER_URL = "http://localhost:8080";
    public static final String DEFAULT_USERNAME = "Player1";

    public static FrontendConfig fromArgsAndEnv(String[] args) {
        String server = envOrDefault("CHESS_SERVER_URL", DEFAULT_SERVER_URL);
        String user = envOrDefault("CHESS_USER", DEFAULT_USERNAME);

        if (args != null) {
            for (String arg : args) {
                if (arg.startsWith("--server=")) {
                    server = arg.substring("--server=".length()).trim();
                } else if (arg.startsWith("--user=")) {
                    user = arg.substring("--user=".length()).trim();
                }
            }
        }
        if (server.endsWith("/")) {
            server = server.substring(0, server.length() - 1);
        }
        return new FrontendConfig(server, user);
    }

    public String wsBaseUrl() {
        if (serverUrl.startsWith("https://")) {
            return "wss://" + serverUrl.substring("https://".length());
        }
        if (serverUrl.startsWith("http://")) {
            return "ws://" + serverUrl.substring("http://".length());
        }
        return "ws://" + serverUrl;
    }

    private static String envOrDefault(String key, String fallback) {
        String val = System.getenv(key);
        return (val == null || val.isBlank()) ? fallback : val.trim();
    }
}
