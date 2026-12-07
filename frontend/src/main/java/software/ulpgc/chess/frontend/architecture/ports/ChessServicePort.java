package software.ulpgc.chess.frontend.architecture.ports;

import software.ulpgc.chess.frontend.architecture.model.FrontendModels.*;

import java.util.List;

/**
 * Puerto de servicio del frontend para comunicarse con el backend.
 * Permite sustituir el adaptador HTTP real por un doble de prueba (mock/fake)
 * sin modificar los casos de uso ni la UI.
 */
public interface ChessServicePort {

    List<RoomView> listRooms();

    RoomView createRoom(String roomName, String player);

    RoomView joinRoom(String roomId, String player, boolean spectator);

    RoomView joinRoomByCode(String code, String player, boolean spectator);

    RoomView getRoom(String roomId);

    RoomView makeMove(String roomId, String player, String from, String to, String promotion);

    HistoryView getHistory(String roomId);

    RoomView resign(String roomId, String player);

    RoomView sendChat(String roomId, String sender, String content);
}
