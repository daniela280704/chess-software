package software.ulpgc.chess.frontend;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.core.model.board.Piece;
import software.ulpgc.chess.core.model.board.Square;
import software.ulpgc.chess.frontend.architecture.model.FrontendModels.HistoryView;
import software.ulpgc.chess.frontend.architecture.model.FrontendModels.RoomEventView;
import software.ulpgc.chess.frontend.architecture.model.FrontendModels.RoomView;
import software.ulpgc.chess.frontend.architecture.ports.ClientObserver;
import software.ulpgc.chess.frontend.architecture.ports.RealtimeEventsPort;
import software.ulpgc.chess.frontend.architecture.usecases.ChessClientController;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifica los casos de uso de interacción del frontend sustituyendo los adaptadores
 * de red (HTTP y WebSocket) por dobles de prueba sin modificar {@link ChessClientController}.
 */
class ChessClientControllerTest {

    private static final RealtimeEventsPort NO_OP_REALTIME = new RealtimeEventsPort() {
        @Override
        public void subscribeToRoom(String roomId, Consumer<RoomEventView> onEvent, Consumer<String> onConnectionStatus) {
            onConnectionStatus.accept("Mock realtime conectado");
        }

        @Override
        public void unsubscribe() {
        }
    };

    @Test
    void twoFrontendControllersPlayAndNavigateReplayUsingFakePort() {
        FakeChessServicePort fakeBackend = new FakeChessServicePort();

        ChessClientController whiteClient = new ChessClientController(fakeBackend, NO_OP_REALTIME, "Clara");
        ChessClientController blackClient = new ChessClientController(fakeBackend, NO_OP_REALTIME, "Daniel");

        List<String> statusMessages = new ArrayList<>();
        whiteClient.addObserver(new ClientObserver() {
            @Override public void onRoomsUpdated(List<RoomView> rooms) {}
            @Override public void onActiveRoomUpdated(RoomView room) {}
            @Override public void onReplayUpdated(HistoryView history, int currentStepIndex, boolean active) {}
            @Override public void onSelectionChanged() {}
            @Override public void onStatusMessage(String message, boolean isError) { statusMessages.add(message); }
        });

        // Clara crea sala y Daniel se une con el código
        whiteClient.createRoom("Sala Test Frontend");
        String code = whiteClient.activeRoom().code();
        blackClient.joinRoomByCode(code, false);

        // Clara selecciona e2 -> se resaltan e3 y e4 -> mueve a e4
        whiteClient.refreshActiveRoom();
        whiteClient.selectSquare(Square.of("e2"));
        assertTrue(whiteClient.highlightedTargets().contains(Square.of("e4")));
        whiteClient.selectSquare(Square.of("e4"));
        assertEquals(1, whiteClient.activeRoom().moves().size());

        // Daniel responde d7-d5 y Clara captura e4xd5
        blackClient.refreshActiveRoom();
        blackClient.makeMove("d7", "d5", null);
        whiteClient.refreshActiveRoom();
        whiteClient.makeMove("e4", "d5", null);

        // Movimiento ilegal produce mensaje de error controlado sin excepción no capturada
        blackClient.refreshActiveRoom();
        blackClient.makeMove("a7", "a4", null);
        assertEquals(3, blackClient.activeRoom().moves().size());

        // Abrir Replay y navegar paso a paso
        whiteClient.openHistoryReplay(null);
        assertTrue(whiteClient.isReplayMode());
        assertEquals(3, whiteClient.replayIndex());

        whiteClient.replayFirst();
        assertEquals(0, whiteClient.replayIndex());
        assertEquals(Piece.WhitePawn, whiteClient.displayedBoard().pieceAt(Square.of("e2")).orElseThrow());

        whiteClient.replayNext();
        assertEquals(1, whiteClient.replayIndex());
        assertEquals(Piece.WhitePawn, whiteClient.displayedBoard().pieceAt(Square.of("e4")).orElseThrow());

        whiteClient.exitReplay();
        assertFalse(whiteClient.isReplayMode());
        assertFalse(statusMessages.isEmpty());
    }
}
