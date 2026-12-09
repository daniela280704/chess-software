package software.ulpgc.chess.frontend.architecture.ports;

import software.ulpgc.chess.frontend.architecture.model.FrontendModels.HistoryView;
import software.ulpgc.chess.frontend.architecture.model.FrontendModels.RoomView;

import java.util.List;

/**
 * Interfaz Observer (Patrón Observer + DIP) que desacopla el controlador de casos de uso
 * del adaptador visual (Swing u otra UI).
 */
public interface ClientObserver {

    void onRoomsUpdated(List<RoomView> rooms);

    void onActiveRoomUpdated(RoomView room);

    void onReplayUpdated(HistoryView history, int currentStepIndex, boolean active);

    void onSelectionChanged();

    void onStatusMessage(String message, boolean isError);

    default void onAuthChanged(String username, boolean authenticated) {
    }
}
