package software.ulpgc.chess.frontend.infrastructure.adapters.network;

import com.google.gson.Gson;
import software.ulpgc.chess.frontend.architecture.model.FrontendModels.RoomEventView;
import software.ulpgc.chess.frontend.architecture.ports.RealtimeEventsPort;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Adaptador de salida en tiempo real sobre WebSocket (JDK 17 HttpClient)
 * con identificación de usuario y reconexión automática ante cierres inesperados.
 */
public class WebSocketRealtimeAdapter implements RealtimeEventsPort {

    private final String wsBaseUrl;
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final Gson gson = new Gson();
    private final ScheduledExecutorService reconnectExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "chess-ws-reconnect");
        t.setDaemon(true);
        return t;
    });

    private volatile WebSocket activeSocket;
    private volatile String subscribedRoomId;
    private volatile String subscribedUsername;
    private volatile boolean manualUnsubscribe;

    public WebSocketRealtimeAdapter(String wsBaseUrl) {
        this.wsBaseUrl = wsBaseUrl.endsWith("/") ? wsBaseUrl.substring(0, wsBaseUrl.length() - 1) : wsBaseUrl;
    }

    @Override
    public synchronized void subscribeToRoom(
            String roomId,
            String username,
            Consumer<RoomEventView> onEvent,
            Consumer<String> onConnectionStatus
    ) {
        unsubscribe();
        this.subscribedRoomId = roomId;
        this.subscribedUsername = username;
        this.manualUnsubscribe = false;
        connect(roomId, username, onEvent, onConnectionStatus);
    }

    private void connect(
            String roomId,
            String username,
            Consumer<RoomEventView> onEvent,
            Consumer<String> onConnectionStatus
    ) {
        if (manualUnsubscribe || !roomId.equals(subscribedRoomId)) {
            return;
        }
        String query = (username != null && !username.isBlank())
                ? "?player=" + URLEncoder.encode(username.trim(), StandardCharsets.UTF_8)
                : "";
        String uri = wsBaseUrl + "/ws/rooms/" + roomId + query;
        StringBuilder buffer = new StringBuilder();

        httpClient.newWebSocketBuilder()
                .buildAsync(URI.create(uri), new WebSocket.Listener() {
                    @Override
                    public void onOpen(WebSocket webSocket) {
                        activeSocket = webSocket;
                        onConnectionStatus.accept("Conectado en tiempo real (WebSocket)");
                        webSocket.request(1);
                    }

                    @Override
                    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                        buffer.append(data);
                        if (last) {
                            String raw = buffer.toString();
                            buffer.setLength(0);
                            try {
                                RoomEventView event = gson.fromJson(raw, RoomEventView.class);
                                if (event != null) {
                                    onEvent.accept(event);
                                }
                            } catch (Exception e) {
                                onConnectionStatus.accept("Error procesando evento WebSocket: " + e.getMessage());
                            }
                        }
                        webSocket.request(1);
                        return CompletableFuture.completedFuture(null);
                    }

                    @Override
                    public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
                        if (!manualUnsubscribe && roomId.equals(subscribedRoomId)) {
                            onConnectionStatus.accept("Reconectando WebSocket...");
                            scheduleReconnect(roomId, username, onEvent, onConnectionStatus);
                        }
                        return CompletableFuture.completedFuture(null);
                    }

                    @Override
                    public void onError(WebSocket webSocket, Throwable error) {
                        if (!manualUnsubscribe && roomId.equals(subscribedRoomId)) {
                            onConnectionStatus.accept("WebSocket interrumpido (" + error.getMessage() + "), reconectando...");
                            scheduleReconnect(roomId, username, onEvent, onConnectionStatus);
                        }
                    }
                })
                .exceptionally(ex -> {
                    if (!manualUnsubscribe && roomId.equals(subscribedRoomId)) {
                        onConnectionStatus.accept("Reintentando conexión WebSocket...");
                        scheduleReconnect(roomId, username, onEvent, onConnectionStatus);
                    }
                    return null;
                });
    }

    private void scheduleReconnect(
            String roomId,
            String username,
            Consumer<RoomEventView> onEvent,
            Consumer<String> onConnectionStatus
    ) {
        reconnectExecutor.schedule(() -> connect(roomId, username, onEvent, onConnectionStatus), 2, TimeUnit.SECONDS);
    }

    @Override
    public synchronized void unsubscribe() {
        this.manualUnsubscribe = true;
        this.subscribedRoomId = null;
        this.subscribedUsername = null;
        if (activeSocket != null) {
            try {
                activeSocket.sendClose(WebSocket.NORMAL_CLOSURE, "leaving room").get(1, TimeUnit.SECONDS);
            } catch (Exception ignored) {
            }
            activeSocket = null;
        }
    }
}
