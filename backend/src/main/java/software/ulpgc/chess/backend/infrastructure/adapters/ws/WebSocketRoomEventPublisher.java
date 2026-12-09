package software.ulpgc.chess.backend.infrastructure.adapters.ws;

import com.google.gson.Gson;
import io.javalin.websocket.WsContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.chess.backend.architecture.ports.RoomEventPublisher;
import software.ulpgc.chess.backend.infrastructure.adapters.http.dto.ApiDtos;
import software.ulpgc.chess.core.model.Room;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;

/**
 * Adaptador de salida en tiempo real sobre WebSocket (Patrón Observer).
 * Indexa sesiones por sessionId, difunde actualizaciones de partida, notifica desconexiones
 * y reconexiones, y programa la victoria automática por abandono si un jugador no reconecta
 * dentro del periodo de gracia configurado.
 */
public class WebSocketRoomEventPublisher implements RoomEventPublisher {

    private record RoomSession(WsContext context, String player) {}

    private static final Logger log = LoggerFactory.getLogger(WebSocketRoomEventPublisher.class);
    private final Gson gson = new Gson();
    private final Map<String, Map<String, RoomSession>> roomSubscribers = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> disconnectedPlayers = new ConcurrentHashMap<>();
    private final Map<String, ScheduledFuture<?>> pendingAbandonTasks = new ConcurrentHashMap<>();
    private final Map<String, WsContext> lobbySubscribers = new ConcurrentHashMap<>();

    private final long disconnectTimeoutSeconds;
    private final ScheduledExecutorService abandonScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "chess-abandon-timer");
        t.setDaemon(true);
        return t;
    });
    private volatile BiConsumer<String, String> onAbandonTimeout;

    public WebSocketRoomEventPublisher() {
        this(60L);
    }

    public WebSocketRoomEventPublisher(long disconnectTimeoutSeconds) {
        this.disconnectTimeoutSeconds = Math.max(1L, disconnectTimeoutSeconds);
    }

    public void setOnAbandonTimeout(BiConsumer<String, String> onAbandonTimeout) {
        this.onAbandonTimeout = onAbandonTimeout;
    }

    public void shutdown() {
        pendingAbandonTasks.values().forEach(f -> f.cancel(false));
        pendingAbandonTasks.clear();
        abandonScheduler.shutdownNow();
    }

    public void subscribeRoom(String roomId, WsContext ctx) {
        subscribeRoom(roomId, null, ctx);
    }

    public void subscribeRoom(String roomId, String rawPlayer, WsContext ctx) {
        String player = (rawPlayer == null || rawPlayer.isBlank()) ? null : rawPlayer.trim();
        Map<String, RoomSession> sessions = roomSubscribers
                .computeIfAbsent(roomId, ignored -> new ConcurrentHashMap<>());
        sessions.put(ctx.sessionId(), new RoomSession(ctx, player));

        log.info("[WS] Cliente {} (player={}) suscrito a sala {} (total={})",
                ctx.sessionId(), player != null ? player : "anon", roomId, sessions.size());

        if (player != null) {
            String normalized = normalize(player);
            cancelAbandonTimer(roomId, normalized);
            Set<String> disconnected = disconnectedPlayers.get(roomId);
            if (disconnected != null && disconnected.remove(normalized)) {
                String payload = gson.toJson(new ApiDtos.RoomEventDto(
                        "PLAYER_RECONNECTED",
                        null,
                        player,
                        "El usuario " + player + " se ha reconectado a la sala"
                ));
                log.info("[WS] Publicando PLAYER_RECONNECTED de '{}' en sala {}", player, roomId);
                broadcastRoom(sessions, payload, ctx.sessionId());
            }
        }
    }

    public void unsubscribeRoom(String roomId, WsContext ctx) {
        Map<String, RoomSession> sessions = roomSubscribers.get(roomId);
        if (sessions == null) {
            return;
        }
        RoomSession removed = sessions.remove(ctx.sessionId());
        if (removed == null) {
            return;
        }

        String player = removed.player();
        log.info("[WS] Cliente {} (player={}) desconectado de sala {}",
                ctx.sessionId(), player != null ? player : "anon", roomId);

        if (player != null) {
            String normalized = normalize(player);
            boolean stillConnected = sessions.values().stream()
                    .anyMatch(s -> s.player() != null && normalize(s.player()).equals(normalized));
            if (!stillConnected) {
                disconnectedPlayers
                        .computeIfAbsent(roomId, ignored -> ConcurrentHashMap.newKeySet())
                        .add(normalized);
                if (!sessions.isEmpty()) {
                    String payload = gson.toJson(new ApiDtos.RoomEventDto(
                            "PLAYER_DISCONNECTED",
                            null,
                            player,
                            "El usuario " + player + " se ha desconectado (abandono en " + disconnectTimeoutSeconds + "s si no reconecta)"
                    ));
                    log.info("[WS] Publicando PLAYER_DISCONNECTED de '{}' en sala {} para {} clientes",
                            player, roomId, sessions.size());
                    broadcastRoom(sessions, payload, null);
                }
                scheduleAbandonTimer(roomId, player, normalized);
            }
        }

        if (sessions.isEmpty()) {
            roomSubscribers.remove(roomId, sessions);
        }
    }

    private void scheduleAbandonTimer(String roomId, String displayPlayer, String normalizedPlayer) {
        BiConsumer<String, String> callback = this.onAbandonTimeout;
        if (callback == null || abandonScheduler.isShutdown()) {
            return;
        }
        String key = abandonKey(roomId, normalizedPlayer);
        cancelAbandonTimer(roomId, normalizedPlayer);
        ScheduledFuture<?> future = abandonScheduler.schedule(() -> {
            pendingAbandonTasks.remove(key);
            Set<String> disconnected = disconnectedPlayers.get(roomId);
            if (disconnected != null && disconnected.contains(normalizedPlayer)) {
                try {
                    callback.accept(roomId, displayPlayer);
                } catch (Exception e) {
                    log.warn("[WS] Error ejecutando abandono automático en sala {}: {}", roomId, e.getMessage());
                }
            }
        }, disconnectTimeoutSeconds, TimeUnit.SECONDS);
        pendingAbandonTasks.put(key, future);
    }

    private void cancelAbandonTimer(String roomId, String normalizedPlayer) {
        ScheduledFuture<?> existing = pendingAbandonTasks.remove(abandonKey(roomId, normalizedPlayer));
        if (existing != null) {
            existing.cancel(false);
        }
    }

    private static String abandonKey(String roomId, String normalizedPlayer) {
        return roomId + "::" + normalizedPlayer;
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
        Map<String, RoomSession> targets = roomSubscribers.get(room.id());
        int count = targets == null ? 0 : targets.size();
        log.info("[WS] Publicando {} en sala {} para {} clientes", eventType, room.code(), count);
        broadcastRoom(targets, payload, null);
        broadcastLobby(lobbySubscribers, payload);
    }

    private void broadcastRoom(Map<String, RoomSession> sessions, String payload, String excludeSessionId) {
        if (sessions == null || sessions.isEmpty()) return;
        for (Map.Entry<String, RoomSession> entry : sessions.entrySet()) {
            if (excludeSessionId != null && excludeSessionId.equals(entry.getKey())) {
                continue;
            }
            WsContext ctx = entry.getValue().context();
            try {
                if (ctx.session.isOpen()) {
                    ctx.send(payload);
                } else {
                    sessions.remove(entry.getKey());
                }
            } catch (Exception e) {
                log.warn("[WS] Error enviando evento a sesión {}: {}", entry.getKey(), e.getMessage());
                sessions.remove(entry.getKey());
            }
        }
    }

    private void broadcastLobby(Map<String, WsContext> contexts, String payload) {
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

    private static String normalize(String player) {
        return player.trim().toLowerCase(Locale.ROOT);
    }
}
