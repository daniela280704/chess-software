package software.ulpgc.chess.backend;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.backend.architecture.exceptions.InvalidMoveException;
import software.ulpgc.chess.backend.architecture.exceptions.UnauthorizedException;
import software.ulpgc.chess.backend.architecture.exceptions.UserAlreadyExistsException;
import software.ulpgc.chess.backend.architecture.model.UserAccount;
import software.ulpgc.chess.backend.architecture.ports.UserRepository;
import software.ulpgc.chess.backend.architecture.usecases.AbandonGameUseCase;
import software.ulpgc.chess.backend.architecture.usecases.CheckGameClockUseCase;
import software.ulpgc.chess.backend.architecture.usecases.CreateRoomUseCase;
import software.ulpgc.chess.backend.architecture.usecases.DrawOfferUseCase;
import software.ulpgc.chess.backend.architecture.usecases.JoinRoomUseCase;
import software.ulpgc.chess.backend.architecture.usecases.LoginUserUseCase;
import software.ulpgc.chess.backend.architecture.usecases.MakeMoveUseCase;
import software.ulpgc.chess.backend.architecture.usecases.RegisterUserUseCase;
import software.ulpgc.chess.backend.architecture.usecases.ResetPasswordUseCase;
import software.ulpgc.chess.backend.infrastructure.adapters.security.InMemoryTokenService;
import software.ulpgc.chess.backend.infrastructure.adapters.security.Pbkdf2PasswordHasher;
import software.ulpgc.chess.core.domain.MoveValidator;
import software.ulpgc.chess.core.model.GameStatus;
import software.ulpgc.chess.core.model.Room;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

class OnlineFeaturesTest {

    private InMemoryRoomRepository roomRepository;
    private RecordingEventPublisher publisher;
    private CreateRoomUseCase createRoom;
    private JoinRoomUseCase joinRoom;
    private MakeMoveUseCase makeMove;
    private DrawOfferUseCase drawOffer;
    private CheckGameClockUseCase checkClock;
    private AbandonGameUseCase abandonGame;

    @BeforeEach
    void setUp() {
        roomRepository = new InMemoryRoomRepository();
        publisher = new RecordingEventPublisher();
        createRoom = new CreateRoomUseCase(roomRepository, publisher);
        joinRoom = new JoinRoomUseCase(roomRepository, publisher);
        makeMove = new MakeMoveUseCase(roomRepository, publisher, MoveValidator.standard());
        drawOffer = new DrawOfferUseCase(roomRepository, publisher);
        checkClock = new CheckGameClockUseCase(roomRepository, publisher);
        abandonGame = new AbandonGameUseCase(roomRepository, publisher);
    }

    @Test
    void registerAndLoginWithPbkdf2AndBearerTokens() {
        UserRepository userRepo = new InMemoryUserRepository();
        Pbkdf2PasswordHasher hasher = new Pbkdf2PasswordHasher();
        InMemoryTokenService tokens = new InMemoryTokenService();

        RegisterUserUseCase register = new RegisterUserUseCase(userRepo, hasher, tokens);
        LoginUserUseCase login = new LoginUserUseCase(userRepo, hasher, tokens);
        ResetPasswordUseCase resetPassword = new ResetPasswordUseCase(userRepo, hasher, tokens);

        RegisterUserUseCase.AuthSession reg = register.execute("Elena", "claveSegura123", "Canarias");
        assertEquals("Elena", reg.username());
        assertEquals("Elena", tokens.resolveUsername(reg.token()).orElseThrow());

        // No almacena contraseña ni palabra de recuperación en claro
        UserAccount stored = userRepo.findByUsername("Elena").orElseThrow();
        assertNotEquals("claveSegura123", stored.passwordHash());
        assertNotEquals("canarias", stored.recoveryHash());

        // Rechaza registro duplicado
        assertThrows(UserAlreadyExistsException.class, () -> register.execute("elena", "otraClave"));

        // Login correcto e incorrecto
        RegisterUserUseCase.AuthSession logged = login.execute("Elena", "claveSegura123");
        assertEquals("Elena", logged.username());
        assertThrows(UnauthorizedException.class, () -> login.execute("Elena", "claveErronea"));

        // Recuperación de contraseña con palabra incorrecta -> 401; con correcta -> actualiza contraseña
        assertThrows(UnauthorizedException.class, () -> resetPassword.execute("Elena", "Incorrecta", "nuevaClave99"));
        RegisterUserUseCase.AuthSession recovered = resetPassword.execute("Elena", "canarias", "nuevaClave99");
        assertEquals("Elena", recovered.username());
        assertThrows(UnauthorizedException.class, () -> login.execute("Elena", "claveSegura123"));
        assertEquals("Elena", login.execute("Elena", "nuevaClave99").username());
    }

    @Test
    void drawOfferDeclineAndAcceptWorkflow() {
        Room room = createRoom.execute("Partida Tablas", "Elena");
        joinRoom.execute(room.code(), "Marcos", false);

        // Elena ofrece tablas -> no puede aceptar su propia oferta
        Room offered = drawOffer.offer(room.id(), "Elena");
        assertEquals("Elena", offered.game().drawOfferedBy());
        assertThrows(InvalidMoveException.class, () -> drawOffer.respond(room.id(), "Elena", true));

        // Marcos rechaza -> la partida continúa
        Room declined = drawOffer.respond(room.id(), "Marcos", false);
        assertNull(declined.game().drawOfferedBy());
        assertEquals(GameStatus.IN_PROGRESS, declined.game().status());

        // Marcos ofrece y Elena acepta -> tablas por acuerdo mutuo
        drawOffer.offer(room.id(), "Marcos");
        Room accepted = drawOffer.respond(room.id(), "Elena", true);
        assertEquals(GameStatus.DRAW, accepted.game().status());
        assertEquals("Tablas por acuerdo mutuo", accepted.game().resultReason());
        assertTrue(publisher.events().stream().anyMatch(e -> "DRAW_ACCEPTED".equals(e.type())));
    }

    @Test
    void automaticDrawDetectedOnThreefoldRepetitionInMakeMove() {
        Room room = createRoom.execute("Triple Repetición", "Elena", 0L, 0L);
        joinRoom.execute(room.code(), "Marcos", false);

        String[][] seq = {
                {"Elena", "g1", "f3"}, {"Marcos", "g8", "f6"}, {"Elena", "f3", "g1"}, {"Marcos", "f6", "g8"},
                {"Elena", "g1", "f3"}, {"Marcos", "g8", "f6"}, {"Elena", "f3", "g1"}, {"Marcos", "f6", "g8"}
        };
        Room last = null;
        for (String[] step : seq) {
            last = makeMove.execute(room.id(), step[0], step[1], step[2], null);
        }
        assertNotNull(last);
        assertEquals(GameStatus.DRAW, last.game().status());
        assertEquals("Tablas por triple repetición", last.game().resultReason());
    }

    @Test
    void clockFlagFallAndAbandonmentFinishGameWithWinner() {
        Room timedRoom = createRoom.execute("Blitz 5s", "Elena", 5L, 0L);
        joinRoom.execute(timedRoom.code(), "Marcos", false);

        // Simular 6 segundos después del inicio del turno de Blancas
        boolean timedOut = checkClock.checkRoom(timedRoom, Instant.now().plusSeconds(6));
        assertTrue(timedOut);
        assertEquals(GameStatus.TIMEOUT, timedRoom.game().status());
        assertEquals("Marcos", timedRoom.game().winner());

        // Abandono por desconexión prolongada (espectador ignorado, jugador activo pierde)
        Room activeRoom = createRoom.execute("Abandono", "Elena", 600L, 0L);
        joinRoom.execute(activeRoom.code(), "Marcos", false);
        joinRoom.execute(activeRoom.code(), "Espectador1", true);

        assertTrue(abandonGame.execute(activeRoom.id(), "Espectador1").isEmpty());
        Room abandoned = abandonGame.execute(activeRoom.id(), "Marcos").orElseThrow();
        assertEquals(GameStatus.ABANDONED, abandoned.game().status());
        assertEquals("Elena", abandoned.game().winner());
    }

    private static class InMemoryUserRepository implements UserRepository {
        private final Map<String, UserAccount> store = new ConcurrentHashMap<>();

        @Override
        public void save(UserAccount account) {
            store.put(account.username().toLowerCase(Locale.ROOT), account);
        }

        @Override
        public Optional<UserAccount> findByUsername(String username) {
            return Optional.ofNullable(store.get(username.trim().toLowerCase(Locale.ROOT)));
        }

        @Override
        public List<UserAccount> findAll() {
            return new ArrayList<>(store.values());
        }
    }
}
