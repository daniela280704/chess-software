package software.ulpgc.chess.backend;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.backend.architecture.usecases.CreateRoomUseCase;
import software.ulpgc.chess.backend.architecture.usecases.JoinRoomUseCase;
import software.ulpgc.chess.backend.architecture.usecases.MakeMoveUseCase;
import software.ulpgc.chess.backend.architecture.usecases.SendChatMessageUseCase;
import software.ulpgc.chess.backend.infrastructure.adapters.persistence.FileGameStore;
import software.ulpgc.chess.backend.infrastructure.adapters.persistence.FileRoomRepository;
import software.ulpgc.chess.backend.infrastructure.adapters.persistence.LoggingRoomRepositoryDecorator;
import software.ulpgc.chess.backend.infrastructure.adapters.persistence.SqliteRoomRepository;
import software.ulpgc.chess.backend.infrastructure.adapters.serialization.GsonRoomSerializer;
import software.ulpgc.chess.core.domain.MoveValidator;
import software.ulpgc.chess.core.model.Room;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifica que tanto el adaptador SQLite como el adaptador de ficheros JSON
 * conservan salas, jugadores, movimientos y chat tras reiniciar el repositorio.
 */
class PersistenceRestartTest {

    @TempDir
    Path tempDir;

    @Test
    void sqlitePersistsRoomsMovesAndChatAcrossRestarts() {
        Path dbFile = tempDir.resolve("chess-test.db");
        RecordingEventPublisher publisher = new RecordingEventPublisher();

        // Primera instancia (antes de reiniciar)
        RoomRepository repo1 = new LoggingRoomRepositoryDecorator(new SqliteRoomRepository(dbFile));
        Room created = new CreateRoomUseCase(repo1, publisher).execute("Sala Persistente SQLite", "Elena");
        new JoinRoomUseCase(repo1, publisher).execute(created.code(), "Marcos", false);
        new MakeMoveUseCase(repo1, publisher, MoveValidator.standard()).execute(created.id(), "Elena", "e2", "e4", null);
        new MakeMoveUseCase(repo1, publisher, MoveValidator.standard()).execute(created.id(), "Marcos", "e7", "e5", null);
        new SendChatMessageUseCase(repo1, publisher).execute(created.id(), "Elena", "Hola desde SQLite");

        // Segunda instancia simulando reinicio del backend
        RoomRepository repo2 = new SqliteRoomRepository(dbFile);
        Room reloaded = repo2.findById(created.id()).orElseThrow();

        assertEquals(created.code(), reloaded.code());
        assertEquals("Elena", reloaded.whitePlayer().username());
        assertEquals("Marcos", reloaded.blackPlayer().orElseThrow().username());
        assertEquals(2, reloaded.game().moves().size());
        assertEquals("e2-e4", reloaded.game().moves().get(0).notation());
        assertEquals(1, reloaded.chatMessages().size());
        assertEquals("Hola desde SQLite", reloaded.chatMessages().get(0).content());
    }

    @Test
    void fileRepositoryPersistsRoomsAcrossRestarts() {
        Path roomsDir = tempDir.resolve("rooms-json");
        RecordingEventPublisher publisher = new RecordingEventPublisher();

        RoomRepository repo1 = new FileRoomRepository(new FileGameStore(roomsDir), new GsonRoomSerializer());
        Room created = new CreateRoomUseCase(repo1, publisher).execute("Sala JSON", "Laura");
        new JoinRoomUseCase(repo1, publisher).execute(created.code(), "Diego", false);
        new MakeMoveUseCase(repo1, publisher, MoveValidator.standard()).execute(created.id(), "Laura", "d2", "d4", null);

        RoomRepository repo2 = new FileRoomRepository(new FileGameStore(roomsDir), new GsonRoomSerializer());
        Room reloaded = repo2.findByCode(created.code()).orElseThrow();
        assertEquals(1, reloaded.game().moves().size());
        assertEquals("d2-d4", reloaded.game().moves().get(0).notation());
    }
}
