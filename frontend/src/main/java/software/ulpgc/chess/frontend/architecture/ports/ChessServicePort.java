package software.ulpgc.chess.frontend.architecture.ports;

import software.ulpgc.chess.frontend.architecture.model.FrontendModels.*;

import java.util.List;

/**
 * Puerto de servicio del frontend para comunicarse con el backend.
 * Permite sustituir el adaptador HTTP real por un doble de prueba (mock/fake)
 * sin modificar los casos de uso ni la UI.
 */
public interface ChessServicePort {

    default AuthSessionView register(String username, String password) {
        return register(username, password, null);
    }

    AuthSessionView register(String username, String password, String recoveryWord);

    AuthSessionView login(String username, String password);

    AuthSessionView resetPassword(String username, String recoveryWord, String newPassword);

    void setAuthToken(String token);

    List<RoomView> listRooms();

    default RoomView createRoom(String roomName, String player) {
        return createRoom(roomName, player, null, null);
    }

    RoomView createRoom(String roomName, String player, Long initialTimeSeconds, Long incrementSeconds);

    RoomView joinRoom(String roomId, String player, boolean spectator);

    RoomView joinRoomByCode(String code, String player, boolean spectator);

    RoomView getRoom(String roomId);

    RoomView makeMove(String roomId, String player, String from, String to, String promotion);

    HistoryView getHistory(String roomId);

    RoomView resign(String roomId, String player);

    RoomView offerDraw(String roomId, String player);

    RoomView respondDraw(String roomId, String player, boolean accept);

    RoomView sendChat(String roomId, String sender, String content);
}
