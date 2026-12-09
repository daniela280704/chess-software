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
import software.ulpgc.chess.frontend.architecture.ports.RealtimeEventsPort;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Casos de uso de interacción del frontend (arquitectura hexagonal ligera).
 * Coordina la sesión del usuario, selección de casillas, movimientos, modo replay
 * y comunicación con el backend a través de puertos inyectados.
 */
public class ChessClientController {

    private final ChessServicePort service;
    private final RealtimeEventsPort realtime;
    private final MoveValidator localValidator = MoveValidator.standard();
    private final List<ClientObserver> observers = new ArrayList<>();

    private volatile String username;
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
        this.username = (initialUsername == null || initialUsername.isBlank()) ? "Jugador1" : initialUsername.trim();
    }

    public void addObserver(ClientObserver observer) {
        observers.add(observer);
    }

    public void dispatch(UiCommand command) {
        command.execute();
    }

    public String username() {
        return username;
    }

    public void setUsername(String username) {
        if (username != null && !username.isBlank()) {
            this.username = username.trim();
        }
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
            notifyStatus("Salas actualizadas (" + rooms.size() + ")", false);
        } catch (Exception e) {
            notifyStatus("Error al consultar salas: " + e.getMessage(), true);
        }
    }

    public void createRoom(String roomName) {
        try {
            RoomView created = service.createRoom(roomName, username);
            enterRoom(created);
            refreshRoomsSilent();
            notifyStatus("Sala creada. Comparte el código: " + created.code(), false);
        } catch (Exception e) {
            notifyStatus("No se pudo crear la sala: " + e.getMessage(), true);
        }
    }

    public void joinRoom(String roomId, boolean spectator) {
        try {
            RoomView joined = service.joinRoom(roomId, username, spectator);
            enterRoom(joined);
            refreshRoomsSilent();
            notifyStatus(spectator
                    ? "Conectado como espectador a sala " + joined.code()
                    : "Unido a la sala " + joined.code(), false);
        } catch (Exception e) {
            notifyStatus("No se pudo unir a la sala: " + e.getMessage(), true);
        }
    }

    public void joinRoomByCode(String code, boolean spectator) {
        try {
            RoomView joined = service.joinRoomByCode(code, username, spectator);
            enterRoom(joined);
            refreshRoomsSilent();
            notifyStatus("Conectado por código a la sala " + joined.code(), false);
        } catch (Exception e) {
            notifyStatus("No se pudo unir con el código '" + code + "': " + e.getMessage(), true);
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
            notifyStatus("Error sincronizando sala: " + e.getMessage(), true);
        }
    }

    public void selectSquare(Square clicked) {
        if (activeRoom == null || replayMode) {
            return;
        }
        if (activeRoom.isSpectator(username)) {
            notifyStatus("Estás en modo espectador: no puedes realizar movimientos.", true);
            return;
        }

        // Si ya había una casilla seleccionada y pulsamos un destino diferente -> intentar mover
        if (selectedSquare != null) {
            if (selectedSquare.equals(clicked)) {
                clearSelection();
                return;
            }
            // Si pulsamos otra pieza propia del mismo color, cambiamos la selección
            Optional<Piece> clickedPiece = activeRoom.toBoard().pieceAt(clicked);
            Color myColor = activeRoom.isWhite(username) ? Color.White : Color.Black;
            if (clickedPiece.isPresent() && clickedPiece.get().color() == myColor) {
                setSelection(clicked);
                return;
            }
            makeMove(selectedSquare.value(), clicked.value(), null);
            return;
        }

        // Selección inicial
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
            notifyStatus("Movimiento registrado: " + from + " → " + to, false);
        } catch (Exception e) {
            clearSelection();
            notifyStatus("Movimiento rechazado: " + e.getMessage(), true);
        }
    }

    public void resign() {
        if (activeRoom == null) return;
        try {
            RoomView updated = service.resign(activeRoom.id(), username);
            this.activeRoom = updated;
            clearSelection();
            notifyActiveRoomUpdated();
            notifyStatus("Partida finalizada por rendición.", false);
        } catch (Exception e) {
            notifyStatus("No se pudo rendir: " + e.getMessage(), true);
        }
    }

    public void sendChat(String content) {
        if (activeRoom == null || content == null || content.isBlank()) return;
        try {
            RoomView updated = service.sendChat(activeRoom.id(), username, content);
            this.activeRoom = updated;
            notifyActiveRoomUpdated();
        } catch (Exception e) {
            notifyStatus("Error enviando chat: " + e.getMessage(), true);
        }
    }

    public void openHistoryReplay(String roomId) {
        try {
            String targetId = roomId != null ? roomId : (activeRoom != null ? activeRoom.id() : null);
            if (targetId == null) {
                notifyStatus("Selecciona primero una sala para consultar el histórico.", true);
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
            notifyStatus("Modo Replay activado (" + history.totalMoves() + " jugadas registradas)", false);
        } catch (Exception e) {
            notifyStatus("Error cargando histórico: " + e.getMessage(), true);
        }
    }

    public void replayFirst() {
        setReplayIndex(0);
    }

    public void replayPrev() {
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

    public void setReplayIndex(int index) {
        if (!replayMode || activeHistory == null || activeHistory.steps().isEmpty()) return;
        this.replayIndex = Math.max(0, Math.min(index, activeHistory.steps().size() - 1));
        notifyReplayUpdated();
    }

    public void exitReplay() {
        this.replayMode = false;
        notifyReplayUpdated();
        notifyActiveRoomUpdated();
        notifyStatus("Volviendo a la partida en directo.", false);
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
                if ("MOVE_PLAYED".equals(event.type()) && event.room().lastMove() != null) {
                    MoveView last = event.room().lastMove();
                    notifyStatus("Actualizado en tiempo real: " + last.player() + " jugó " + last.notation(), false);
                } else if ("PLAYER_JOINED".equals(event.type())) {
                    notifyStatus("Se ha unido un rival a la sala: " + event.room().blackPlayer(), false);
                } else if ("GAME_RESIGNED".equals(event.type())) {
                    notifyStatus("Partida finalizada por rendición. Gana " + event.room().winner(), false);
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
        String rolePrefix = isOpponent ? "El rival " : "El usuario ";
        String fallback = event.message() != null
                ? event.message()
                : (disconnected ? "Un participante se ha desconectado de la sala" : "Un participante se ha reconectado a la sala");
        String text = affectedPlayer != null
                ? rolePrefix + affectedPlayer + (disconnected ? " se ha desconectado de la sala" : " se ha reconectado a la sala")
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
}
