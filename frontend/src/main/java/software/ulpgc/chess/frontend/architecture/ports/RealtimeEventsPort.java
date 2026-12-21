package software.ulpgc.chess.frontend.architecture.ports;

import software.ulpgc.chess.frontend.architecture.model.FrontendModels.RoomEventView;

import java.util.function.Consumer;

/**
 * Outbound port for receiving real-time events from the backend (WebSocket).
 */
public interface RealtimeEventsPort {

    void subscribeToRoom(String roomId, String username, Consumer<RoomEventView> onEvent, Consumer<String> onConnectionStatus);

    void unsubscribe();
}
