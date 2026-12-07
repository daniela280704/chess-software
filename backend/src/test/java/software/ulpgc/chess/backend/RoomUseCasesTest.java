package software.ulpgc.chess.backend;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.backend.architecture.exceptions.InvalidMoveException;
import software.ulpgc.chess.backend.architecture.exceptions.RoomFullException;
import software.ulpgc.chess.backend.architecture.exceptions.RoomNotFoundException;
import software.ulpgc.chess.backend.architecture.usecases.CreateRoomUseCase;
import software.ulpgc.chess.backend.architecture.usecases.GetGameHistoryUseCase;
import software.ulpgc.chess.backend.architecture.usecases.JoinRoomUseCase;
import software.ulpgc.chess.backend.architecture.usecases.MakeMoveUseCase;
import software.ulpgc.chess.backend.architecture.usecases.ResignGameUseCase;
import software.ulpgc.chess.backend.architecture.usecases.SendChatMessageUseCase;
import software.ulpgc.chess.core.domain.MoveValidator;
import software.ulpgc.chess.core.model.GameStatus;
import software.ulpgc.chess.core.model.Room;

import static org.junit.jupiter.api.Assertions.*;

class RoomUseCasesTest {

    private InMemoryRoomRepository repository;
    private RecordingEventPublisher publisher;
    private CreateRoomUseCase createRoom;
    private JoinRoomUseCase joinRoom;
    private MakeMoveUseCase makeMove;
    private GetGameHistoryUseCase getHistory;
    private ResignGameUseCase resign;
    private SendChatMessageUseCase sendChat;

    @BeforeEach
    void setUp() {
        repository = new InMemoryRoomRepository();
        publisher = new RecordingEventPublisher();
        createRoom = new CreateRoomUseCase(repository, publisher);
        joinRoom = new JoinRoomUseCase(repository, publisher);
        makeMove = new MakeMoveUseCase(repository, publisher, MoveValidator.standard());
        getHistory = new GetGameHistoryUseCase(repository);
        resign = new ResignGameUseCase(repository, publisher);
        sendChat = new SendChatMessageUseCase(repository, publisher);
    }

    @Test
    void fullRoomLifecycleWithTwoPlayersSpectatorMovesHistoryAndChat() {
        Room created = createRoom.execute("Partida IS2", "Alice");
        assertEquals(GameStatus.WAITING, created.game().status());
        assertEquals(6, created.code().length());

        // Second player joins using the 6-char room code
        Room joined = joinRoom.execute(created.code(), "Bob", false);
        assertEquals(GameStatus.IN_PROGRESS, joined.game().status());
        assertEquals("Bob", joined.blackPlayer().orElseThrow().username());

        // Third player rejected as active player, accepted as spectator
        assertThrows(RoomFullException.class, () -> joinRoom.execute(created.id(), "Charlie", false));
        Room withSpectator = joinRoom.execute(created.id(), "Charlie", true);
        assertEquals(1, withSpectator.spectators().size());

        // Valid moves
        makeMove.execute(created.id(), "Alice", "e2", "e4", null);
        makeMove.execute(created.id(), "Bob", "d7", "d5", null);
        makeMove.execute(created.id(), "Alice", "e4", "d5", null);

        // Chat
        Room withChat = sendChat.execute(created.id(), "Alice", "Buena partida!");
        assertEquals(1, withChat.chatMessages().size());

        // History via Iterator + MaterialEvaluator
        GetGameHistoryUseCase.GameHistory history = getHistory.execute(created.id());
        assertEquals(4, history.steps().size()); // initial + 3 moves
        assertEquals(0, history.steps().get(0).material().balance());
        assertEquals(1, history.steps().get(3).material().balance());
        assertEquals("e4xd5", history.steps().get(3).move().notation());

        // Events published
        assertTrue(publisher.events().stream().anyMatch(e -> e.type().equals("ROOM_CREATED")));
        assertTrue(publisher.events().stream().anyMatch(e -> e.type().equals("PLAYER_JOINED")));
        assertTrue(publisher.events().stream().anyMatch(e -> e.type().equals("MOVE_PLAYED")));
        assertTrue(publisher.events().stream().anyMatch(e -> e.type().equals("CHAT_MESSAGE")));
    }

    @Test
    void rejectsIllegalMovesWrongTurnNonExistentRoomAndResignEndsGame() {
        assertThrows(RoomNotFoundException.class, () -> makeMove.execute("no-existe", "Alice", "e2", "e4", null));

        Room room = createRoom.execute("Test Errores", "Alice");
        // Cannot move before opponent joins
        assertThrows(InvalidMoveException.class, () -> makeMove.execute(room.id(), "Alice", "e2", "e4", null));

        joinRoom.execute(room.id(), "Bob", false);
        // Bob tries to move on White's turn
        assertThrows(InvalidMoveException.class, () -> makeMove.execute(room.id(), "Bob", "e7", "e5", null));
        // Alice tries illegal pawn jump
        assertThrows(InvalidMoveException.class, () -> makeMove.execute(room.id(), "Alice", "e2", "e5", null));

        // Bob resigns -> Alice wins
        Room resigned = resign.execute(room.id(), "Bob");
        assertEquals(GameStatus.RESIGNED, resigned.game().status());
        assertEquals("Alice", resigned.game().winner());
        assertThrows(InvalidMoveException.class, () -> makeMove.execute(room.id(), "Alice", "e2", "e4", null));
    }
}
