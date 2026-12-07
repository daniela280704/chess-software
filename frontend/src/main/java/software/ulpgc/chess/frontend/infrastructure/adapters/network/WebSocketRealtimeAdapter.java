package software.ulpgc.chess.frontend.infrastructure.adapters.network;

import com.google.gson.Gson;
import software.ulpgc.chess.frontend.architecture.model.FrontendModels.RoomEventView;
import software.ulpgc.chess.frontend.architecture.ports.RealtimeEventsPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.concurrent.CompletionStage;
import java.util.function.Consumer;

/**
 * Adaptador de salida en tiempo real sobre WebSocket (JDK 17 HttpClient).
 */
public class WebSocketRealtimeAdapter implements RealtimeEventsPort {

    private final String wsBaseUrl;
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final Gson gson = new Gson();
    private volatile WebSocket activeSocket;

    public WebSocketRealtimeAdapter(String wsBaseUrl) {
        this.wsBaseUrl = wsBaseUrl.endsWith("/") ? wsBaseUrl.substring(0, wsBaseUrl.length() - 1) : wsBaseUrl;
    }

    @Override
    public synchronized void subscribeToRoom(
            String roomId,
            Consumer<RoomEventView> onEvent,
            Consumer<String> onConnectionStatus
    ) {
        unsubscribe();
        String uri = wsBaseUrl + "/ws/rooms/" + roomId;
        StringBuilder buffer = new StringBuilder();

        httpClient.newWebSocketBuilder()
                .buildAsync(URI.create(uri), new WebSocket.Listener() {
                    @Override
                    public void onOpen(WebSocket webSocket) {
                        activeSocket = webSocket;
                        onConnectionStatus.accept("Conectado en tiempo real (WebSocket)");
                        WebSocket.Listener.super.onOpen(webSocket);
                    }

                    @Override
                    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                        buffer.append(data);
                        if (last) {
                            String raw = buffer.toString();
                            buffer.setLength(0);
                            try {
                                RoomEventView event = gson.fromJson(raw, RoomEventView.class);
                                onEvent.accept(event);
                            } catch (Exception ignored) {
                            }
                        }
                        return WebSocket.Listener.super.onText(webSocket, data, last);
                    }

                    @Override
                    public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
                        onConnectionStatus.accept("Canal WebSocket cerrado");
                        return WebSocket.Listener.super.onClose(webSocket, statusCode, reason);
                    }

                    @Override
                    public void onError(WebSocket webSocket, Throwable error) {
                        onConnectionStatus.accept("WebSocket desconectado: " + error.getMessage());
                    }
                })
                .exceptionally(ex -> {
                    onConnectionStatus.accept("Sin conexión WebSocket (usa 'Sincronizar'): " + ex.getMessage());
                    return null;
                });
    }

    @Override
    public synchronized void unsubscribe() {
        if (activeSocket != null) {
            try {
                activeSocket.sendClose(WebSocket.NORMAL_CLOSURE, "leaving room");
            } catch (Exception ignored) {
            }
            activeSocket = null;
        }
    }
}
