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
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies frontend interaction use cases by replacing network adapters
 * (HTTP and WebSocket) with test doubles without modifying {@link ChessClientController}.
 */
class ChessClientControllerTest {

    private static final RealtimeEventsPort NO_OP_REALTIME = new RealtimeEventsPort() {
        @Override
        public void subscribeToRoom(String roomId, String username, Consumer<RoomEventView> onEvent, Consumer<String> onConnectionStatus) {
            onConnectionStatus.accept("Mock realtime connected");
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

        // Clara creates a room and Daniel joins by code
        whiteClient.createRoom("Frontend Test Room");
        String code = whiteClient.activeRoom().code();
        blackClient.joinRoomByCode(code, false);

        // Clara selects e2 -> e3 and e4 are highlighted -> moves to e4
        whiteClient.refreshActiveRoom();
        whiteClient.selectSquare(Square.of("e2"));
        assertTrue(whiteClient.highlightedTargets().contains(Square.of("e4")));
        whiteClient.selectSquare(Square.of("e4"));
        assertEquals(1, whiteClient.activeRoom().moves().size());

        // Daniel replies d7-d5 and Clara captures e4xd5
        blackClient.refreshActiveRoom();
        blackClient.makeMove("d7", "d5", null);
        whiteClient.refreshActiveRoom();
        whiteClient.makeMove("e4", "d5", null);

        // Illegal move produces a controlled error message with no uncaught exception
        blackClient.refreshActiveRoom();
        blackClient.makeMove("a7", "a4", null);
        assertEquals(3, blackClient.activeRoom().moves().size());

        // Open Replay and step through moves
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

    @Test
    void notifiesObserverWhenOpponentDisconnectsAndReconnects() {
        FakeChessServicePort fakeBackend = new FakeChessServicePort();
        AtomicReference<Consumer<RoomEventView>> capturedEventSink = new AtomicReference<>();
        AtomicBoolean unsubscribed = new AtomicBoolean(false);

        RealtimeEventsPort stubRealtime = new RealtimeEventsPort() {
            @Override
            public void subscribeToRoom(String roomId, String username, Consumer<RoomEventView> onEvent, Consumer<String> onConnectionStatus) {
                capturedEventSink.set(onEvent);
                onConnectionStatus.accept("Connected as " + username);
            }

            @Override
            public void unsubscribe() {
                unsubscribed.set(true);
            }
        };

        ChessClientController whiteClient = new ChessClientController(fakeBackend, stubRealtime, "Elena");
        ChessClientController blackClient = new ChessClientController(fakeBackend, NO_OP_REALTIME, "Marcos");

        List<String> errorAlerts = new ArrayList<>();
        List<String> infoMessages = new ArrayList<>();
        whiteClient.addObserver(new ClientObserver() {
            @Override public void onRoomsUpdated(List<RoomView> rooms) {}
            @Override public void onActiveRoomUpdated(RoomView room) {}
            @Override public void onReplayUpdated(HistoryView history, int currentStepIndex, boolean active) {}
            @Override public void onSelectionChanged() {}
            @Override public void onStatusMessage(String message, boolean isError) {
                if (isError) errorAlerts.add(message);
                else infoMessages.add(message);
            }
        });

        whiteClient.createRoom("Presence Room");
        blackClient.joinRoomByCode(whiteClient.activeRoom().code(), false);
        whiteClient.refreshActiveRoom();

        assertNotNull(capturedEventSink.get());

        // Simulate opponent Marcos disconnecting
        capturedEventSink.get().accept(new RoomEventView(
                "PLAYER_DISCONNECTED", null, "Marcos", "User Marcos disconnected from the room"
        ));
        assertTrue(errorAlerts.stream().anyMatch(m -> m.contains("Opponent") && m.contains("Marcos") && m.contains("disconnected")));

        // Simulate opponent Marcos reconnecting
        capturedEventSink.get().accept(new RoomEventView(
                "PLAYER_RECONNECTED", null, "Marcos", "User Marcos reconnected to the room"
        ));
        assertTrue(infoMessages.stream().anyMatch(m -> m.contains("Opponent") && m.contains("Marcos") && m.contains("reconnected")));

        // Shutting down the client cancels the WebSocket subscription
        whiteClient.shutdown();
        assertTrue(unsubscribed.get());
    }

    @Test
    void supportsAuthDrawOffersAndUnderpromotionChooser() {
        FakeChessServicePort fakeBackend = new FakeChessServicePort();
        ChessClientController whiteClient = new ChessClientController(fakeBackend, NO_OP_REALTIME, "Guest");
        ChessClientController blackClient = new ChessClientController(fakeBackend, NO_OP_REALTIME, "Opponent");

        // 1. Registration with recovery word, Bearer token, logout, password recovery, and login
        assertTrue(whiteClient.register("ElenaPro", "pass1234", "GranCanaria"));
        assertTrue(whiteClient.isAuthenticated());
        assertEquals("ElenaPro", whiteClient.username());
        assertNotNull(fakeBackend.currentAuthToken());

        whiteClient.logout();
        assertFalse(whiteClient.isAuthenticated());
        assertNull(fakeBackend.currentAuthToken());
        assertFalse(whiteClient.resetPassword("ElenaPro", "WrongWord", "newPass"));
        assertTrue(whiteClient.resetPassword("ElenaPro", "grancanaria", "newPass"));
        assertTrue(whiteClient.isAuthenticated());
        whiteClient.logout();
        assertTrue(whiteClient.login("ElenaPro", "newPass"));
        assertTrue(whiteClient.isAuthenticated());

        // 2. Underpromotion to Knight (N) through the PromotionChooser port
        AtomicBoolean chooserCalled = new AtomicBoolean(false);
        whiteClient.setPromotionChooser(color -> {
            chooserCalled.set(true);
            return "N";
        });

        whiteClient.createRoom("Underpromotion", 300L, 2L);
        String code = whiteClient.activeRoom().code();
        blackClient.joinRoomByCode(code, false);

        // Legal sequence to advance the white pawn from a2 to b7 (ready to capture black rook on a8)
        String[][] prep = {
                {"a2", "a4"}, {"b7", "b5"},
                {"a4", "b5"}, {"g8", "f6"},
                {"b5", "b6"}, {"f6", "g8"},
                {"b6", "b7"}, {"g8", "f6"}
        };
        for (int i = 0; i < prep.length; i++) {
            if (i % 2 == 0) {
                whiteClient.refreshActiveRoom();
                whiteClient.makeMove(prep[i][0], prep[i][1], null);
            } else {
                blackClient.refreshActiveRoom();
                blackClient.makeMove(prep[i][0], prep[i][1], null);
            }
        }

        // Elena selects b7 -> a8 (captures rook and promotes to Knight via PromotionChooser)
        whiteClient.refreshActiveRoom();
        whiteClient.selectSquare(Square.of("b7"));
        whiteClient.selectSquare(Square.of("a8"));
        assertTrue(chooserCalled.get());
        assertEquals(Piece.WhiteKnight, whiteClient.displayedBoard().pieceAt(Square.of("a8")).orElseThrow());

        // 3. Draw offer and acceptance
        whiteClient.offerDraw();
        assertEquals("ElenaPro", whiteClient.activeRoom().drawOfferedBy());
        blackClient.refreshActiveRoom();
        blackClient.respondDraw(true);
        assertEquals("DRAW", blackClient.activeRoom().status());
    }
}
