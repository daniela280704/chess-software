package software.ulpgc.chess.backend;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.chess.backend.infrastructure.BackendMain;
import software.ulpgc.chess.backend.infrastructure.adapters.http.JavalinHttpServer;
import software.ulpgc.chess.backend.infrastructure.config.BackendConfig;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class JavalinIntegrationTest {

    @TempDir
    Path tempDir;

    private JavalinHttpServer server;
    private String baseUrl;
    private final HttpClient client = HttpClient.newHttpClient();
    private final Gson gson = new Gson();

    @BeforeEach
    void setUp() {
        BackendConfig config = new BackendConfig(0, "sqlite", tempDir);
        server = BackendMain.bootstrap(config);
        int port = server.start(0);
        baseUrl = "http://localhost:" + port;
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop();
        }
    }

    @Test
    void endToEndHttpWorkflowAndErrorResponses() throws Exception {
        // 1. Health
        HttpResponse<String> health = get("/api/health");
        assertEquals(200, health.statusCode());

        // 2. Create room
        HttpResponse<String> createRes = post("/api/rooms", "{\"name\":\"Torneo ULPGC\",\"player\":\"Ana\"}");
        assertEquals(201, createRes.statusCode());
        JsonObject roomJson = gson.fromJson(createRes.body(), JsonObject.class);
        String roomId = roomJson.get("id").getAsString();
        String code = roomJson.get("code").getAsString();

        // 3. Join by code
        HttpResponse<String> joinRes = post("/api/rooms/join-by-code",
                "{\"code\":\"" + code + "\",\"player\":\"Luis\",\"spectator\":false}");
        assertEquals(200, joinRes.statusCode());
        assertEquals("IN_PROGRESS", gson.fromJson(joinRes.body(), JsonObject.class).get("status").getAsString());

        // 4. Valid move
        HttpResponse<String> moveRes = post("/api/rooms/" + roomId + "/moves",
                "{\"player\":\"Ana\",\"from\":\"e2\",\"to\":\"e4\"}");
        assertEquals(200, moveRes.statusCode());

        // 5. Invalid move -> 400 with structured error
        HttpResponse<String> badMoveRes = post("/api/rooms/" + roomId + "/moves",
                "{\"player\":\"Luis\",\"from\":\"e7\",\"to\":\"e4\"}");
        assertEquals(400, badMoveRes.statusCode());
        assertEquals("INVALID_MOVE", gson.fromJson(badMoveRes.body(), JsonObject.class).get("code").getAsString());

        // 6. Non-existent room -> 404
        HttpResponse<String> notFound = get("/api/rooms/id-inexistente");
        assertEquals(404, notFound.statusCode());
        assertEquals("ROOM_NOT_FOUND", gson.fromJson(notFound.body(), JsonObject.class).get("code").getAsString());

        // 7. History endpoint
        HttpResponse<String> historyRes = get("/api/rooms/" + roomId + "/history");
        assertEquals(200, historyRes.statusCode());
        JsonObject historyJson = gson.fromJson(historyRes.body(), JsonObject.class);
        assertEquals(1, historyJson.get("totalMoves").getAsInt());
        assertEquals(2, historyJson.getAsJsonArray("steps").size());
    }

    @Test
    void broadcastsMoveInRealTimeOverWebSocketToOpponent() throws Exception {
        HttpResponse<String> createRes = post("/api/rooms", "{\"name\":\"WS Test\",\"player\":\"Elena\"}");
        JsonObject roomJson = gson.fromJson(createRes.body(), JsonObject.class);
        String roomId = roomJson.get("id").getAsString();
        String code = roomJson.get("code").getAsString();

        post("/api/rooms/join-by-code", "{\"code\":\"" + code + "\",\"player\":\"Marcos\",\"spectator\":false}");

        CompletableFuture<String> receivedMessage = new CompletableFuture<>();
        StringBuilder buffer = new StringBuilder();
        String wsUrl = baseUrl.replace("http://", "ws://") + "/ws/rooms/" + roomId;

        WebSocket ws = client.newWebSocketBuilder()
                .buildAsync(URI.create(wsUrl), new WebSocket.Listener() {
                    @Override
                    public void onOpen(WebSocket webSocket) {
                        webSocket.request(1);
                    }

                    @Override
                    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                        buffer.append(data);
                        if (last) {
                            receivedMessage.complete(buffer.toString());
                            buffer.setLength(0);
                        }
                        webSocket.request(1);
                        return CompletableFuture.completedFuture(null);
                    }
                })
                .get(5, TimeUnit.SECONDS);

        // Give Javalin onConnect a brief moment to register session
        Thread.sleep(150);

        // Player 1 plays e2 -> e4
        HttpResponse<String> moveRes = post("/api/rooms/" + roomId + "/moves",
                "{\"player\":\"Elena\",\"from\":\"e2\",\"to\":\"e4\"}");
        assertEquals(200, moveRes.statusCode());

        // Player 2 must receive MOVE_PLAYED over WebSocket immediately
        String payload = receivedMessage.get(5, TimeUnit.SECONDS);
        JsonObject event = gson.fromJson(payload, JsonObject.class);
        assertEquals("MOVE_PLAYED", event.get("type").getAsString());
        assertEquals("P", event.getAsJsonObject("room").getAsJsonObject("board").get("e4").getAsString());

        ws.sendClose(WebSocket.NORMAL_CLOSURE, "done");
    }

    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + path)).GET().build();
        return client.send(req, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String json) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return client.send(req, HttpResponse.BodyHandlers.ofString());
    }
}
