package software.ulpgc.chess.frontend.architecture.ports;

import software.ulpgc.chess.frontend.architecture.model.FrontendModels.RoomEventView;

import java.util.function.Consumer;

/**
 * Puerto de salida para recibir eventos en tiempo real desde el backend (WebSocket).
 */
public interface RealtimeEventsPort {

    void subscribeToRoom(String roomId, String username, Consumer<RoomEventView> onEvent, Consumer<String> onConnectionStatus);

    void unsubscribe();
}
