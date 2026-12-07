package software.ulpgc.chess.backend.infrastructure.adapters.ws;

import com.google.gson.Gson;
import io.javalin.websocket.WsContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.chess.backend.architecture.ports.RoomEventPublisher;
import software.ulpgc.chess.backend.infrastructure.adapters.http.dto.ApiDtos;
import software.ulpgc.chess.core.model.Room;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Adaptador de salida en tiempo real sobre WebSocket (Patrón Observer).
 * Indexa sesiones por sessionId para evitar fugas entre WsConnectContext y WsCloseContext
 * y difunde actualizaciones a todos los clientes conectados a una sala.
 */
public class WebSocketRoomEventPublisher implements RoomEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(WebSocketRoomEventPublisher.class);
    private final Gson gson = new Gson();
    private final Map<String, Map<String, WsContext>> roomSubscribers = new ConcurrentHashMap<>();
    private final Map<String, WsContext> lobbySubscribers = new ConcurrentHashMap<>();

    public void subscribeRoom(String roomId, WsContext ctx) {
        roomSubscribers
                .computeIfAbsent(roomId, ignored -> new ConcurrentHashMap<>())
                .put(ctx.sessionId(), ctx);
        log.info("[WS] Cliente {} suscrito a sala {} (total={})",
                ctx.sessionId(), roomId, roomSubscribers.get(roomId).size());
    }

    public void unsubscribeRoom(String roomId, WsContext ctx) {
        Map<String, WsContext> map = roomSubscribers.get(roomId);
        if (map != null) {
            map.remove(ctx.sessionId());
            if (map.isEmpty()) {
                roomSubscribers.remove(roomId);
            }
        }
        log.info("[WS] Cliente {} desconectado de sala {}", ctx.sessionId(), roomId);
    }

    public void subscribeLobby(WsContext ctx) {
        lobbySubscribers.put(ctx.sessionId(), ctx);
    }

    public void unsubscribeLobby(WsContext ctx) {
        lobbySubscribers.remove(ctx.sessionId());
    }

    @Override
    public void publish(String eventType, Room room) {
        String payload = gson.toJson(new ApiDtos.RoomEventDto(eventType, ApiDtos.RoomDto.from(room)));
        Map<String, WsContext> targets = roomSubscribers.get(room.id());
        int count = targets == null ? 0 : targets.size();
        log.info("[WS] Publicando {} en sala {} para {} clientes", eventType, room.code(), count);
        broadcast(targets, payload);
        broadcast(lobbySubscribers, payload);
    }

    private void broadcast(Map<String, WsContext> contexts, String payload) {
        if (contexts == null || contexts.isEmpty()) return;
        for (Map.Entry<String, WsContext> entry : contexts.entrySet()) {
            WsContext ctx = entry.getValue();
            try {
                if (ctx.session.isOpen()) {
                    ctx.send(payload);
                } else {
                    contexts.remove(entry.getKey());
                }
            } catch (Exception e) {
                log.warn("[WS] Error enviando evento a sesión {}: {}", entry.getKey(), e.getMessage());
                contexts.remove(entry.getKey());
            }
        }
    }
}
