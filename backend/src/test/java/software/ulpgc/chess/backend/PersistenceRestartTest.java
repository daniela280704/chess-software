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

    @Test
    void usersClocksAndDrawOffersPersistAcrossRestarts() {
        Path dbFile = tempDir.resolve("users-and-clocks.db");
        Path usersJson = tempDir.resolve("users.json");

        var hasher = new software.ulpgc.chess.backend.infrastructure.adapters.security.Pbkdf2PasswordHasher();
        var tokens = new software.ulpgc.chess.backend.infrastructure.adapters.security.InMemoryTokenService();

        var sqliteUsers1 = new software.ulpgc.chess.backend.infrastructure.adapters.persistence.SqliteUserRepository(dbFile);
        new software.ulpgc.chess.backend.architecture.usecases.RegisterUserUseCase(sqliteUsers1, hasher, tokens)
                .execute("Daniela", "pass1234");
        var sqliteUsers2 = new software.ulpgc.chess.backend.infrastructure.adapters.persistence.SqliteUserRepository(dbFile);
        assertTrue(sqliteUsers2.findByUsername("Daniela").isPresent());

        var fileUsers1 = new software.ulpgc.chess.backend.infrastructure.adapters.persistence.FileUserRepository(usersJson);
        new software.ulpgc.chess.backend.architecture.usecases.RegisterUserUseCase(fileUsers1, hasher, tokens)
                .execute("Carlos", "pass5678");
        var fileUsers2 = new software.ulpgc.chess.backend.infrastructure.adapters.persistence.FileUserRepository(usersJson);
        assertTrue(fileUsers2.findByUsername("Carlos").isPresent());

        RecordingEventPublisher publisher = new RecordingEventPublisher();
        RoomRepository repo1 = new SqliteRoomRepository(dbFile);
        Room room = new CreateRoomUseCase(repo1, publisher).execute("Blitz 3+2", "Daniela", 180L, 2L);
        new JoinRoomUseCase(repo1, publisher).execute(room.code(), "Carlos", false);
        new software.ulpgc.chess.backend.architecture.usecases.DrawOfferUseCase(repo1, publisher).offer(room.id(), "Daniela");

        RoomRepository repo2 = new SqliteRoomRepository(dbFile);
        Room reloaded = repo2.findById(room.id()).orElseThrow();
        assertEquals(180L, reloaded.game().initialTimeSeconds());
        assertEquals(2L, reloaded.game().incrementSeconds());
        assertEquals("Daniela", reloaded.game().drawOfferedBy());
    }
}
