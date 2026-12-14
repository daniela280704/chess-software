package software.ulpgc.chess.backend.infrastructure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.chess.backend.architecture.ports.PasswordHasher;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.backend.architecture.ports.TokenService;
import software.ulpgc.chess.backend.architecture.ports.UserRepository;
import software.ulpgc.chess.backend.architecture.usecases.AbandonGameUseCase;
import software.ulpgc.chess.backend.architecture.usecases.CheckGameClockUseCase;
import software.ulpgc.chess.backend.architecture.usecases.CreateRoomUseCase;
import software.ulpgc.chess.backend.architecture.usecases.DrawOfferUseCase;
import software.ulpgc.chess.backend.architecture.usecases.GetGameHistoryUseCase;
import software.ulpgc.chess.backend.architecture.usecases.GetRoomUseCase;
import software.ulpgc.chess.backend.architecture.usecases.JoinRoomUseCase;
import software.ulpgc.chess.backend.architecture.usecases.ListRoomsUseCase;
import software.ulpgc.chess.backend.architecture.usecases.LoginUserUseCase;
import software.ulpgc.chess.backend.architecture.usecases.MakeMoveUseCase;
import software.ulpgc.chess.backend.architecture.usecases.RegisterUserUseCase;
import software.ulpgc.chess.backend.architecture.usecases.ResignGameUseCase;
import software.ulpgc.chess.backend.architecture.usecases.ResetPasswordUseCase;
import software.ulpgc.chess.backend.architecture.usecases.SendChatMessageUseCase;
import software.ulpgc.chess.backend.infrastructure.adapters.http.JavalinHttpServer;
import software.ulpgc.chess.backend.infrastructure.adapters.persistence.FileGameStore;
import software.ulpgc.chess.backend.infrastructure.adapters.persistence.FileRoomRepository;
import software.ulpgc.chess.backend.infrastructure.adapters.persistence.FileUserRepository;
import software.ulpgc.chess.backend.infrastructure.adapters.persistence.LoggingRoomRepositoryDecorator;
import software.ulpgc.chess.backend.infrastructure.adapters.persistence.SqliteRoomRepository;
import software.ulpgc.chess.backend.infrastructure.adapters.persistence.SqliteUserRepository;
import software.ulpgc.chess.backend.infrastructure.adapters.security.InMemoryTokenService;
import software.ulpgc.chess.backend.infrastructure.adapters.security.Pbkdf2PasswordHasher;
import software.ulpgc.chess.backend.infrastructure.adapters.serialization.GsonRoomSerializer;
import software.ulpgc.chess.backend.infrastructure.adapters.ws.WebSocketRoomEventPublisher;
import software.ulpgc.chess.backend.infrastructure.config.BackendConfig;
import software.ulpgc.chess.core.domain.MoveValidator;

/**
 * Composition Root del backend: instancia los adaptadores de salida,
 * inyecta dependencias en los casos de uso y arranca el servidor HTTP/WebSocket.
 */
public class BackendMain {

    private static final Logger log = LoggerFactory.getLogger(BackendMain.class);

    public static void main(String[] args) {
        BackendConfig config = BackendConfig.fromArgsAndEnv(args);
        JavalinHttpServer server = bootstrap(config);
        int port = server.start(config.port());
        log.info("Chess Backend iniciado en http://localhost:{} (persistencia={}, datos={}, abandono={}s, authObligatoria={})",
                port, config.storageType(), config.dataDir().toAbsolutePath(),
                config.disconnectTimeoutSeconds(), config.authRequired());
    }

    public static JavalinHttpServer bootstrap(BackendConfig config) {
        RoomRepository baseRepository = createRoomRepository(config);
        RoomRepository repository = new LoggingRoomRepositoryDecorator(baseRepository);
        UserRepository userRepository = createUserRepository(config);
        PasswordHasher passwordHasher = new Pbkdf2PasswordHasher();
        TokenService tokenService = new InMemoryTokenService();

        WebSocketRoomEventPublisher wsPublisher = new WebSocketRoomEventPublisher(config.disconnectTimeoutSeconds());
        AbandonGameUseCase abandonGameUseCase = new AbandonGameUseCase(repository, wsPublisher);
        wsPublisher.setOnAbandonTimeout(abandonGameUseCase::execute);

        CheckGameClockUseCase checkGameClockUseCase = new CheckGameClockUseCase(repository, wsPublisher);
        MoveValidator validator = MoveValidator.standard();

        return new JavalinHttpServer(
                new CreateRoomUseCase(repository, wsPublisher),
                new ListRoomsUseCase(repository),
                new GetRoomUseCase(repository, checkGameClockUseCase),
                new JoinRoomUseCase(repository, wsPublisher),
                new MakeMoveUseCase(repository, wsPublisher, validator),
                new GetGameHistoryUseCase(repository),
                new ResignGameUseCase(repository, wsPublisher),
                new DrawOfferUseCase(repository, wsPublisher),
                new SendChatMessageUseCase(repository, wsPublisher),
                new RegisterUserUseCase(userRepository, passwordHasher, tokenService),
                new LoginUserUseCase(userRepository, passwordHasher, tokenService),
                new ResetPasswordUseCase(userRepository, passwordHasher, tokenService),
                checkGameClockUseCase,
                userRepository,
                tokenService,
                config.authRequired(),
                wsPublisher
        );
    }

    private static RoomRepository createRoomRepository(BackendConfig config) {
        if ("file".equalsIgnoreCase(config.storageType())) {
            return new FileRoomRepository(new FileGameStore(config.fileStoreDir()), new GsonRoomSerializer());
        }
        return new SqliteRoomRepository(config.sqliteFile());
    }

    private static UserRepository createUserRepository(BackendConfig config) {
        if ("file".equalsIgnoreCase(config.storageType())) {
            return new FileUserRepository(config.usersJsonFile());
        }
        return new SqliteUserRepository(config.sqliteFile());
    }
}
