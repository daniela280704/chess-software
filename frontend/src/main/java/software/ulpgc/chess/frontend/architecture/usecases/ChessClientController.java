package software.ulpgc.chess.frontend.architecture.usecases;

import software.ulpgc.chess.core.domain.MoveValidator;
import software.ulpgc.chess.core.model.Board;
import software.ulpgc.chess.core.model.Game;
import software.ulpgc.chess.core.model.Move;
import software.ulpgc.chess.core.model.Position;
import software.ulpgc.chess.core.model.board.Color;
import software.ulpgc.chess.core.model.board.Piece;
import software.ulpgc.chess.core.model.board.Square;
import software.ulpgc.chess.frontend.architecture.commands.UiCommand;
import software.ulpgc.chess.frontend.architecture.model.FrontendModels.*;
import software.ulpgc.chess.frontend.architecture.ports.ChessServicePort;
import software.ulpgc.chess.frontend.architecture.ports.ClientObserver;
import software.ulpgc.chess.frontend.architecture.ports.PromotionChooser;
import software.ulpgc.chess.frontend.architecture.ports.RealtimeEventsPort;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Frontend interaction use cases (lightweight hexagonal architecture).
 * Coordinates authentication, user session, square selection, underpromotion,
 * moves, draw agreements, replay mode, and backend communication
 * through injected ports.
 */
public class ChessClientController {

    private final ChessServicePort service;
    private final RealtimeEventsPort realtime;
    private final MoveValidator localValidator = MoveValidator.standard();
    private final List<ClientObserver> observers = new ArrayList<>();

    private volatile PromotionChooser promotionChooser = color -> "Q";
    private volatile String username;
    private volatile boolean authenticated = false;
    private volatile List<RoomView> rooms = List.of();
    private volatile RoomView activeRoom;
    private volatile HistoryView activeHistory;
    private volatile boolean replayMode = false;
    private volatile int replayIndex = 0;

    private volatile Square selectedSquare;
    private volatile List<Square> highlightedTargets = List.of();

    public ChessClientController(ChessServicePort service, RealtimeEventsPort realtime, String initialUsername) {
        this.service = service;
        this.realtime = realtime;
        this.username = (initialUsername == null || initialUsername.isBlank()) ? "Player1" : initialUsername.trim();
    }

    public void addObserver(ClientObserver observer) {
        observers.add(observer);
    }

    public void setPromotionChooser(PromotionChooser chooser) {
        this.promotionChooser = chooser != null ? chooser : (color -> "Q");
    }

    public void dispatch(UiCommand command) {
        command.execute();
    }

    public String username() {
        return username;
    }

    public boolean isAuthenticated() {
        return authenticated;
    }

    public void setUsername(String username) {
        if (username != null && !username.isBlank()) {
            String next = username.trim();
            if (!next.equals(this.username)) {
                this.username = next;
                this.authenticated = false;
                service.setAuthToken(null);
                notifyAuthChanged();
            }
        }
    }

    public boolean register(String user, String password) {
        return register(user, password, null);
    }

    public boolean register(String user, String password, String recoveryWord) {
        try {
            AuthSessionView session = service.register(user, password, recoveryWord);
            this.username = session.username();
            this.authenticated = true;
            service.setAuthToken(session.token());
            notifyAuthChanged();
            notifyStatus("Account registered and signed in as " + session.username(), false);
            return true;
        } catch (Exception e) {
            notifyStatus(e.getMessage(), true);
            return false;
        }
    }

    public boolean login(String user, String password) {
        try {
            AuthSessionView session = service.login(user, password);
            this.username = session.username();
            this.authenticated = true;
            service.setAuthToken(session.token());
            notifyAuthChanged();
            notifyStatus("Signed in as " + session.username(), false);
            return true;
        } catch (Exception e) {
            notifyStatus(e.getMessage(), true);
            return false;
        }
    }

    public boolean resetPassword(String user, String recoveryWord, String newPassword) {
        try {
            AuthSessionView session = service.resetPassword(user, recoveryWord, newPassword);
            this.username = session.username();
            this.authenticated = true;
            service.setAuthToken(session.token());
            notifyAuthChanged();
            notifyStatus("Password reset and signed in as " + session.username(), false);
            return true;
        } catch (Exception e) {
            notifyStatus(e.getMessage(), true);
            return false;
        }
    }

    public void logout() {
        this.authenticated = false;
        service.setAuthToken(null);
        notifyAuthChanged();
        notifyStatus("Signed out (guest mode: " + username + ")", false);
    }

    public List<RoomView> rooms() {
        return Collections.unmodifiableList(rooms);
    }

    public RoomView activeRoom() {
        return activeRoom;
    }

    public HistoryView activeHistory() {
        return activeHistory;
    }

    public boolean isReplayMode() {
        return replayMode;
    }

    public int replayIndex() {
        return replayIndex;
    }

    public Square selectedSquare() {
        return selectedSquare;
    }

    public List<Square> highlightedTargets() {
        return highlightedTargets;
    }

    public Board displayedBoard() {
        if (replayMode && activeHistory != null && !activeHistory.steps().isEmpty()) {
            int safe = Math.max(0, Math.min(replayIndex, activeHistory.steps().size() - 1));
            return activeHistory.steps().get(safe).toBoard();
        }
        return activeRoom != null ? activeRoom.toBoard() : Board.startingPosition();
    }

    public MoveView displayedLastMove() {
        if (replayMode && activeHistory != null && !activeHistory.steps().isEmpty()) {
            int safe = Math.max(0, Math.min(replayIndex, activeHistory.steps().size() - 1));
            return activeHistory.steps().get(safe).move();
        }
        return activeRoom != null ? activeRoom.lastMove() : null;
    }

    public MaterialView displayedMaterial() {
        if (replayMode && activeHistory != null && !activeHistory.steps().isEmpty()) {
            int safe = Math.max(0, Math.min(replayIndex, activeHistory.steps().size() - 1));
            return activeHistory.steps().get(safe).material();
        }
        return activeRoom != null ? activeRoom.material() : null;
    }

    public void refreshRooms() {
        try {
            this.rooms = service.listRooms();
            notifyRoomsUpdated();
            notifyStatus("Rooms updated (" + rooms.size() + ")", false);
        } catch (Exception e) {
            notifyStatus("Error fetching rooms: " + e.getMessage(), true);
        }
    }

    public void createRoom(String roomName) {
        createRoom(roomName, null, null);
    }

    public void createRoom(String roomName, Long initialTimeSeconds, Long incrementSeconds) {
        try {
            RoomView created = service.createRoom(roomName, username, initialTimeSeconds, incrementSeconds);
            enterRoom(created);
            refreshRoomsSilent();
            notifyStatus("Room created. Share the code: " + created.code(), false);
        } catch (Exception e) {
            notifyStatus("Could not create room: " + e.getMessage(), true);
        }
    }

    public void joinRoom(String roomId, boolean spectator) {
        try {
            RoomView joined = service.joinRoom(roomId, username, spectator);
            enterRoom(joined);
            refreshRoomsSilent();
            notifyStatus(spectator
                    ? "Connected as spectator to room " + joined.code()
                    : "Joined room " + joined.code(), false);
        } catch (Exception e) {
            notifyStatus("Could not join room: " + e.getMessage(), true);
        }
    }

    public void joinRoomByCode(String code, boolean spectator) {
        try {
            RoomView joined = service.joinRoomByCode(code, username, spectator);
            enterRoom(joined);
            refreshRoomsSilent();
            notifyStatus("Connected by code to room " + joined.code(), false);
        } catch (Exception e) {
            notifyStatus("Could not join with code '" + code + "': " + e.getMessage(), true);
        }
    }

    public void refreshActiveRoom() {
        if (activeRoom == null) return;
        try {
            RoomView updated = service.getRoom(activeRoom.id());
            this.activeRoom = updated;
            clearSelection();
            notifyActiveRoomUpdated();
        } catch (Exception e) {
            notifyStatus("Error syncing room: " + e.getMessage(), true);
        }
    }

    public void selectSquare(Square clicked) {
        if (activeRoom == null || replayMode) {
            return;
        }
        if (activeRoom.isSpectator(username)) {
            notifyStatus("You are in spectator mode: you cannot make moves.", true);
            return;
        }

        // If a square was already selected and we click a different destination -> attempt to move
        if (selectedSquare != null) {
            if (selectedSquare.equals(clicked)) {
                clearSelection();
                return;
            }
            Board board = activeRoom.toBoard();
            Optional<Piece> clickedPiece = board.pieceAt(clicked);
            Color myColor = activeRoom.isWhite(username) ? Color.White : Color.Black;
            if (clickedPiece.isPresent() && clickedPiece.get().color() == myColor) {
                setSelection(clicked);
                return;
            }

            String promotion = null;
            Optional<Piece> movingPiece = board.pieceAt(selectedSquare);
            if (movingPiece.isPresent()
                    && movingPiece.get().isPawn()
                    && clicked.isLastRank()
                    && highlightedTargets.contains(clicked)) {
                promotion = promotionChooser.choosePromotion(myColor);
                if (promotion == null) {
                    clearSelection();
                    return;
                }
            }
            makeMove(selectedSquare.value(), clicked.value(), promotion);
            return;
        }

        // Initial selection
        Optional<Piece> piece = activeRoom.toBoard().pieceAt(clicked);
        if (piece.isEmpty()) {
            return;
        }
        setSelection(clicked);
    }

    public void makeMove(String from, String to, String promotion) {
        if (activeRoom == null) return;
        try {
            RoomView updated = service.makeMove(activeRoom.id(), username, from, to, promotion);
            this.activeRoom = updated;
            clearSelection();
            notifyActiveRoomUpdated();
            if ("DRAW".equals(updated.status()) && updated.resultReason() != null) {
                notifyStatus(updated.resultReason(), false);
            } else {
                notifyStatus("Move recorded: " + from + " → " + to, false);
            }
        } catch (Exception e) {
            clearSelection();
            notifyStatus("Move rejected: " + e.getMessage(), true);
        }
    }

    public void resign() {
        if (activeRoom == null) return;
        try {
            RoomView updated = service.resign(activeRoom.id(), username);
            this.activeRoom = updated;
            clearSelection();
            notifyActiveRoomUpdated();
            notifyStatus("Game ended by resignation.", false);
        } catch (Exception e) {
            notifyStatus("Could not resign: " + e.getMessage(), true);
        }
    }

    public void offerDraw() {
        if (activeRoom == null) return;
        try {
            RoomView updated = service.offerDraw(activeRoom.id(), username);
            this.activeRoom = updated;
            notifyActiveRoomUpdated();
            if ("DRAW".equals(updated.status())) {
                notifyStatus("Game ended in a draw by mutual agreement.", false);
            } else {
                notifyStatus("You offered a draw to your opponent.", false);
            }
        } catch (Exception e) {
            notifyStatus("Could not offer a draw: " + e.getMessage(), true);
        }
    }

    public void respondDraw(boolean accept) {
        if (activeRoom == null) return;
        try {
            RoomView updated = service.respondDraw(activeRoom.id(), username, accept);
            this.activeRoom = updated;
            clearSelection();
            notifyActiveRoomUpdated();
            notifyStatus(accept
                    ? "You accepted the draw. Game ended in a draw."
                    : "You declined the draw offer.", false);
        } catch (Exception e) {
            notifyStatus("Could not respond to the draw offer: " + e.getMessage(), true);
        }
    }

    public void sendChat(String content) {
        if (activeRoom == null || content == null || content.isBlank()) return;
        try {
            RoomView updated = service.sendChat(activeRoom.id(), username, content);
            this.activeRoom = updated;
            notifyActiveRoomUpdated();
        } catch (Exception e) {
            notifyStatus("Error sending chat message: " + e.getMessage(), true);
        }
    }

    public void openHistoryReplay(String roomId) {
        try {
            String targetId = roomId != null ? roomId : (activeRoom != null ? activeRoom.id() : null);
            if (targetId == null) {
                notifyStatus("Select a room first to view the history.", true);
                return;
            }
            HistoryView history = service.getHistory(targetId);
            if (activeRoom == null || !activeRoom.id().equals(targetId)) {
                this.activeRoom = service.getRoom(targetId);
                notifyActiveRoomUpdated();
            }
            this.activeHistory = history;
            this.replayMode = true;
            this.replayIndex = Math.max(0, history.steps().size() - 1);
            clearSelection();
            notifyReplayUpdated();
            notifyStatus("Replay mode enabled (" + history.totalMoves() + " recorded moves)", false);
        } catch (Exception e) {
            notifyStatus("Error loading history: " + e.getMessage(), true);
        }
    }

    public void replayFirst() {
        if (!replayMode) {
            jumpToReplayStep(0);
            return;
        }
        setReplayIndex(0);
    }

    public void replayPrev() {
        if (!replayMode) {
            if (activeRoom != null && activeRoom.moves() != null && !activeRoom.moves().isEmpty()) {
                jumpToReplayStep(activeRoom.moves().size() - 1);
            }
            return;
        }
        setReplayIndex(replayIndex - 1);
    }

    public void replayNext() {
        setReplayIndex(replayIndex + 1);
    }

    public void replayLast() {
        if (activeHistory != null) {
            setReplayIndex(activeHistory.steps().size() - 1);
        }
    }

    public void jumpToReplayStep(int ply) {
        if (activeRoom == null) return;
        try {
            if (!replayMode || activeHistory == null || !activeRoom.id().equals(activeHistory.roomId())) {
                HistoryView history = service.getHistory(activeRoom.id());
                this.activeHistory = history;
                this.replayMode = true;
                clearSelection();
            }
            setReplayIndex(ply);
        } catch (Exception e) {
            notifyStatus("Error loading history: " + e.getMessage(), true);
        }
    }

    public void setReplayIndex(int index) {
        if (!replayMode || activeHistory == null || activeHistory.steps().isEmpty()) return;
        this.replayIndex = Math.max(0, Math.min(index, activeHistory.steps().size() - 1));
        notifyReplayUpdated();
    }

    public void exitReplay() {
        this.replayMode = false;
        notifyReplayUpdated();
        notifyActiveRoomUpdated();
        notifyStatus("Returning to the live game.", false);
    }

    public void leaveRoom() {
        realtime.unsubscribe();
        this.activeRoom = null;
        this.activeHistory = null;
        this.replayMode = false;
        clearSelection();
        notifyActiveRoomUpdated();
        refreshRooms();
    }

    public void shutdown() {
        realtime.unsubscribe();
    }

    public void reportNotice(String message, boolean isError) {
        notifyStatus(message, isError);
    }

    private void enterRoom(RoomView room) {
        realtime.unsubscribe();
        this.activeRoom = room;
        this.replayMode = false;
        this.activeHistory = null;
        clearSelection();
        notifyActiveRoomUpdated();

        realtime.subscribeToRoom(
                room.id(),
                username,
                this::handleRoomEvent,
                statusMsg -> notifyStatus(statusMsg, false)
        );
    }

    private void handleRoomEvent(RoomEventView event) {
        if (event == null) {
            return;
        }
        if ("PLAYER_DISCONNECTED".equals(event.type())) {
            handlePresenceEvent(event, true);
            return;
        }
        if ("PLAYER_RECONNECTED".equals(event.type())) {
            handlePresenceEvent(event, false);
            return;
        }
        if (event.room() != null) {
            this.activeRoom = event.room();
            if (!replayMode) {
                clearSelection();
                notifyActiveRoomUpdated();
                switch (event.type()) {
                    case "MOVE_PLAYED" -> {
                        if ("DRAW".equals(event.room().status()) && event.room().resultReason() != null) {
                            notifyStatus(event.room().resultReason(), false);
                        } else if (event.room().lastMove() != null) {
                            MoveView last = event.room().lastMove();
                            notifyStatus("Updated in real time: " + last.player() + " played " + last.notation(), false);
                        }
                    }
                    case "PLAYER_JOINED" -> notifyStatus("Opponent joined the room: " + event.room().blackPlayer(), false);
                    case "GAME_RESIGNED" -> notifyStatus("Game ended by resignation. Winner: " + event.room().winner(), false);
                    case "GAME_TIMEOUT" -> notifyStatus("Time expired (flag fall). Winner: " + event.room().winner(), true);
                    case "GAME_ABANDONED" -> notifyStatus("Victory by abandonment after prolonged disconnection. Winner: " + event.room().winner(), true);
                    case "DRAW_OFFERED" -> {
                        String by = event.room().drawOfferedBy();
                        if (by != null && !by.equalsIgnoreCase(username)) {
                            notifyStatus("Opponent " + by + " offered a draw. You can accept or decline it in the side panel.", true);
                        }
                    }
                    case "DRAW_ACCEPTED" -> notifyStatus("Draw by mutual agreement. Game over.", false);
                    case "DRAW_DECLINED" -> notifyStatus("The draw offer was declined.", false);
                    default -> {
                    }
                }
            }
        }
    }

    private void handlePresenceEvent(RoomEventView event, boolean disconnected) {
        String affectedPlayer = event.player();
        if (affectedPlayer != null && affectedPlayer.equalsIgnoreCase(this.username)) {
            return;
        }
        boolean isOpponent = affectedPlayer != null
                && activeRoom != null
                && (activeRoom.isWhite(affectedPlayer) || activeRoom.isBlack(affectedPlayer));
        String rolePrefix = isOpponent ? "Opponent " : "User ";
        String fallback = event.message() != null
                ? event.message()
                : (disconnected ? "A participant disconnected from the room" : "A participant reconnected to the room");
        String text = affectedPlayer != null
                ? rolePrefix + affectedPlayer + (disconnected ? " disconnected from the room" : " reconnected to the room")
                : fallback;
        notifyStatus(text, disconnected);
    }

    private void setSelection(Square square) {
        this.selectedSquare = square;
        Position reconstructed = reconstructPosition(activeRoom);
        this.highlightedTargets = localValidator.legalTargetsFrom(reconstructed, square);
        notifySelectionChanged();
    }

    private void clearSelection() {
        this.selectedSquare = null;
        this.highlightedTargets = List.of();
        notifySelectionChanged();
    }

    private Position reconstructPosition(RoomView room) {
        Game game = new Game();
        if (room != null && room.moves() != null) {
            for (MoveView mv : room.moves()) {
                Piece promo = (mv.promotion() != null && !mv.promotion().isBlank())
                        ? Piece.of(mv.promotion().charAt(0))
                        : null;
                game.appendMove(Move.of(mv.from(), mv.to(), promo, mv.player()));
            }
        }
        return game.currentPosition();
    }

    private void refreshRoomsSilent() {
        try {
            this.rooms = service.listRooms();
            notifyRoomsUpdated();
        } catch (Exception ignored) {
        }
    }

    private void notifyRoomsUpdated() {
        observers.forEach(o -> o.onRoomsUpdated(rooms));
    }

    private void notifyActiveRoomUpdated() {
        observers.forEach(o -> o.onActiveRoomUpdated(activeRoom));
    }

    private void notifyReplayUpdated() {
        observers.forEach(o -> o.onReplayUpdated(activeHistory, replayIndex, replayMode));
    }

    private void notifySelectionChanged() {
        observers.forEach(ClientObserver::onSelectionChanged);
    }

    private void notifyStatus(String msg, boolean isError) {
        observers.forEach(o -> o.onStatusMessage(msg, isError));
    }

    private void notifyAuthChanged() {
        observers.forEach(o -> o.onAuthChanged(username, authenticated));
    }
}
