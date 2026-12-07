package software.ulpgc.chess.backend.infrastructure.adapters.ws;

import com.google.gson.Gson;
import io.javalin.websocket.WsContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.chess.backend.architecture.ports.RoomEventPublisher;
import software.ulpgc.chess.backend.infrastructure.adapters.http.dto.ApiDtos;
import software.ulpgc.chess.core.model.Room;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Adaptador de salida en tiempo real sobre WebSocket (Patrón Observer).
 * Difunde actualizaciones a los clientes suscritos a una sala o al lobby global.
 */
public class WebSocketRoomEventPublisher implements RoomEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(WebSocketRoomEventPublisher.class);
    private final Gson gson = new Gson();
    private final Map<String, Set<WsContext>> roomSubscribers = new ConcurrentHashMap<>();
    private final Set<WsContext> lobbySubscribers = ConcurrentHashMap.newKeySet();

    public void subscribeRoom(String roomId, WsContext ctx) {
        roomSubscribers.computeIfAbsent(roomId, ignored -> ConcurrentHashMap.newKeySet()).add(ctx);
        log.info("[WS] Cliente suscrito a sala {}", roomId);
    }

    public void unsubscribeRoom(String roomId, WsContext ctx) {
        Set<WsContext> set = roomSubscribers.get(roomId);
        if (set != null) {
            set.remove(ctx);
            if (set.isEmpty()) {
                roomSubscribers.remove(roomId);
            }
        }
    }

    public void subscribeLobby(WsContext ctx) {
        lobbySubscribers.add(ctx);
    }

    public void unsubscribeLobby(WsContext ctx) {
        lobbySubscribers.remove(ctx);
    }

    @Override
    public void publish(String eventType, Room room) {
        String payload = gson.toJson(new ApiDtos.RoomEventDto(eventType, ApiDtos.RoomDto.from(room)));
        broadcast(roomSubscribers.get(room.id()), payload);
        broadcast(lobbySubscribers, payload);
    }

    private void broadcast(Set<WsContext> contexts, String payload) {
        if (contexts == null || contexts.isEmpty()) return;
        for (WsContext ctx : contexts) {
            try {
                if (ctx.session.isOpen()) {
                    ctx.send(payload);
                }
            } catch (Exception e) {
                log.warn("[WS] Error enviando evento a sesión WebSocket: {}", e.getMessage());
            }
        }
    }
}
