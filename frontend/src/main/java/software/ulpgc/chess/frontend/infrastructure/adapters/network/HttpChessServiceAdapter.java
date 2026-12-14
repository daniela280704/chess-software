package software.ulpgc.chess.frontend.infrastructure.adapters.network;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import software.ulpgc.chess.frontend.architecture.model.FrontendModels.*;
import software.ulpgc.chess.frontend.architecture.ports.ChessServicePort;

import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Adaptador de salida HTTP que implementa {@link ChessServicePort} utilizando
 * el cliente estándar de Java 17 y Gson, con soporte de tokens Bearer.
 */
public class HttpChessServiceAdapter implements ChessServicePort {

    private static final Type ROOM_LIST_TYPE = new TypeToken<List<RoomView>>() {}.getType();

    private final String baseUrl;
    private final HttpClient httpClient;
    private final Gson gson = new Gson();
    private volatile String authToken;

    public HttpChessServiceAdapter(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @Override
    public void setAuthToken(String token) {
        this.authToken = (token == null || token.isBlank()) ? null : token.trim();
    }

    @Override
    public AuthSessionView register(String username, String password, String recoveryWord) {
        Map<String, Object> body = new HashMap<>();
        body.put("username", username);
        body.put("password", password);
        if (recoveryWord != null && !recoveryWord.isBlank()) {
            body.put("recoveryWord", recoveryWord);
        }
        return gson.fromJson(sendPost("/api/auth/register", body), AuthSessionView.class);
    }

    @Override
    public AuthSessionView login(String username, String password) {
        Map<String, Object> body = Map.of("username", username, "password", password);
        return gson.fromJson(sendPost("/api/auth/login", body), AuthSessionView.class);
    }

    @Override
    public AuthSessionView resetPassword(String username, String recoveryWord, String newPassword) {
        Map<String, Object> body = Map.of(
                "username", username,
                "recoveryWord", recoveryWord,
                "newPassword", newPassword
        );
        return gson.fromJson(sendPost("/api/auth/reset-password", body), AuthSessionView.class);
    }

    @Override
    public List<RoomView> listRooms() {
        String json = sendGet("/api/rooms");
        List<RoomView> rooms = gson.fromJson(json, ROOM_LIST_TYPE);
        return rooms == null ? List.of() : rooms;
    }

    @Override
    public RoomView createRoom(String roomName, String player, Long initialTimeSeconds, Long incrementSeconds) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", roomName);
        body.put("player", player);
        if (initialTimeSeconds != null) {
            body.put("initialTimeSeconds", initialTimeSeconds);
        }
        if (incrementSeconds != null) {
            body.put("incrementSeconds", incrementSeconds);
        }
        return gson.fromJson(sendPost("/api/rooms", body), RoomView.class);
    }

    @Override
    public RoomView joinRoom(String roomId, String player, boolean spectator) {
        Map<String, Object> body = new HashMap<>();
        body.put("player", player);
        body.put("spectator", spectator);
        return gson.fromJson(sendPost("/api/rooms/" + roomId + "/join", body), RoomView.class);
    }

    @Override
    public RoomView joinRoomByCode(String code, String player, boolean spectator) {
        Map<String, Object> body = new HashMap<>();
        body.put("code", code);
        body.put("player", player);
        body.put("spectator", spectator);
        return gson.fromJson(sendPost("/api/rooms/join-by-code", body), RoomView.class);
    }

    @Override
    public RoomView getRoom(String roomId) {
        return gson.fromJson(sendGet("/api/rooms/" + roomId), RoomView.class);
    }

    @Override
    public RoomView makeMove(String roomId, String player, String from, String to, String promotion) {
        Map<String, Object> body = new HashMap<>();
        body.put("player", player);
        body.put("from", from);
        body.put("to", to);
        if (promotion != null && !promotion.isBlank()) {
            body.put("promotion", promotion);
        }
        return gson.fromJson(sendPost("/api/rooms/" + roomId + "/moves", body), RoomView.class);
    }

    @Override
    public HistoryView getHistory(String roomId) {
        return gson.fromJson(sendGet("/api/rooms/" + roomId + "/history"), HistoryView.class);
    }

    @Override
    public RoomView resign(String roomId, String player) {
        Map<String, Object> body = Map.of("player", player);
        return gson.fromJson(sendPost("/api/rooms/" + roomId + "/resign", body), RoomView.class);
    }

    @Override
    public RoomView offerDraw(String roomId, String player) {
        Map<String, Object> body = Map.of("player", player);
        return gson.fromJson(sendPost("/api/rooms/" + roomId + "/draw/offer", body), RoomView.class);
    }

    @Override
    public RoomView respondDraw(String roomId, String player, boolean accept) {
        Map<String, Object> body = Map.of("player", player, "accept", accept);
        return gson.fromJson(sendPost("/api/rooms/" + roomId + "/draw/respond", body), RoomView.class);
    }

    @Override
    public RoomView sendChat(String roomId, String sender, String content) {
        Map<String, Object> body = Map.of("sender", sender, "content", content);
        return gson.fromJson(sendPost("/api/rooms/" + roomId + "/chat", body), RoomView.class);
    }

    private String sendGet(String path) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(10))
                .GET();
        attachAuthHeader(builder);
        return execute(builder.build());
    }

    private String sendPost(String path, Object payload) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(payload), StandardCharsets.UTF_8));
        attachAuthHeader(builder);
        return execute(builder.build());
    }

    private void attachAuthHeader(HttpRequest.Builder builder) {
        String token = this.authToken;
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
    }

    private String execute(HttpRequest request) {
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return response.body();
            }
            throw parseError(response.statusCode(), response.body());
        } catch (BackendApiException e) {
            throw e;
        } catch (Exception e) {
            throw new BackendApiException(0, "CONNECTION_ERROR",
                    "No se pudo conectar con el backend en " + baseUrl + " (" + e.getMessage() + ")");
        }
    }

    private BackendApiException parseError(int status, String body) {
        try {
            JsonObject obj = gson.fromJson(body, JsonObject.class);
            String code = obj != null && obj.has("code") ? obj.get("code").getAsString() : "HTTP_" + status;
            String message = obj != null && obj.has("message") ? obj.get("message").getAsString() : body;
            return new BackendApiException(status, code, message);
        } catch (Exception ignored) {
            return new BackendApiException(status, "HTTP_" + status, "Error HTTP " + status + ": " + body);
        }
    }
}
