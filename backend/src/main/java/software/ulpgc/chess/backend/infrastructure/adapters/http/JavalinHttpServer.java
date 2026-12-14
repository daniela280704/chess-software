package software.ulpgc.chess.backend.infrastructure.adapters.http;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import io.javalin.Javalin;
import io.javalin.http.Context;
import software.ulpgc.chess.backend.architecture.Operation;
import software.ulpgc.chess.backend.architecture.exceptions.DomainException;
import software.ulpgc.chess.backend.architecture.exceptions.InvalidMoveException;
import software.ulpgc.chess.backend.architecture.exceptions.RoomFullException;
import software.ulpgc.chess.backend.architecture.exceptions.RoomNotFoundException;
import software.ulpgc.chess.backend.architecture.exceptions.UnauthorizedException;
import software.ulpgc.chess.backend.architecture.exceptions.UserAlreadyExistsException;
import software.ulpgc.chess.backend.architecture.exceptions.ValidationException;
import software.ulpgc.chess.backend.architecture.ports.TokenService;
import software.ulpgc.chess.backend.architecture.ports.UserRepository;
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
import software.ulpgc.chess.backend.infrastructure.adapters.http.dto.ApiDtos;
import software.ulpgc.chess.backend.infrastructure.adapters.ws.WebSocketRoomEventPublisher;
import software.ulpgc.chess.core.model.Room;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Adaptador de entrada HTTP REST + WebSocket sobre Javalin 6.
 * Delega toda la lógica de negocio en los casos de uso inyectados.
 */
public class JavalinHttpServer {

    private final Gson gson = new Gson();
    private final CreateRoomUseCase createRoomUseCase;
    private final ListRoomsUseCase listRoomsUseCase;
    private final GetRoomUseCase getRoomUseCase;
    private final JoinRoomUseCase joinRoomUseCase;
    private final MakeMoveUseCase makeMoveUseCase;
    private final GetGameHistoryUseCase getGameHistoryUseCase;
    private final ResignGameUseCase resignGameUseCase;
    private final DrawOfferUseCase drawOfferUseCase;
    private final SendChatMessageUseCase sendChatMessageUseCase;
    private final RegisterUserUseCase registerUserUseCase;
    private final LoginUserUseCase loginUserUseCase;
    private final ResetPasswordUseCase resetPasswordUseCase;
    private final CheckGameClockUseCase checkGameClockUseCase;
    private final UserRepository userRepository;
    private final TokenService tokenService;
    private final boolean authRequired;
    private final WebSocketRoomEventPublisher wsPublisher;

    private Javalin app;
    private ScheduledExecutorService clockScheduler;

    public JavalinHttpServer(
            CreateRoomUseCase createRoomUseCase,
            ListRoomsUseCase listRoomsUseCase,
            GetRoomUseCase getRoomUseCase,
            JoinRoomUseCase joinRoomUseCase,
            MakeMoveUseCase makeMoveUseCase,
            GetGameHistoryUseCase getGameHistoryUseCase,
            ResignGameUseCase resignGameUseCase,
            DrawOfferUseCase drawOfferUseCase,
            SendChatMessageUseCase sendChatMessageUseCase,
            RegisterUserUseCase registerUserUseCase,
            LoginUserUseCase loginUserUseCase,
            ResetPasswordUseCase resetPasswordUseCase,
            CheckGameClockUseCase checkGameClockUseCase,
            UserRepository userRepository,
            TokenService tokenService,
            boolean authRequired,
            WebSocketRoomEventPublisher wsPublisher
    ) {
        this.createRoomUseCase = createRoomUseCase;
        this.listRoomsUseCase = listRoomsUseCase;
        this.getRoomUseCase = getRoomUseCase;
        this.joinRoomUseCase = joinRoomUseCase;
        this.makeMoveUseCase = makeMoveUseCase;
        this.getGameHistoryUseCase = getGameHistoryUseCase;
        this.resignGameUseCase = resignGameUseCase;
        this.drawOfferUseCase = drawOfferUseCase;
        this.sendChatMessageUseCase = sendChatMessageUseCase;
        this.registerUserUseCase = registerUserUseCase;
        this.loginUserUseCase = loginUserUseCase;
        this.resetPasswordUseCase = resetPasswordUseCase;
        this.checkGameClockUseCase = checkGameClockUseCase;
        this.userRepository = userRepository;
        this.tokenService = tokenService;
        this.authRequired = authRequired;
        this.wsPublisher = wsPublisher;
    }

    public int start(int port) {
        app = Javalin.create(config -> {
            config.bundledPlugins.enableCors(cors -> cors.addRule(rule -> rule.anyHost()));
        });

        registerRoutes(app);
        registerWebSockets(app);
        registerExceptionHandlers(app);

        app.start(port);
        startClockScheduler();
        return app.port();
    }

    public void stop() {
        if (clockScheduler != null) {
            clockScheduler.shutdownNow();
            clockScheduler = null;
        }
        wsPublisher.shutdown();
        if (app != null) {
            app.stop();
        }
    }

    private void startClockScheduler() {
        clockScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "chess-clock-watcher");
            t.setDaemon(true);
            return t;
        });
        clockScheduler.scheduleAtFixedRate(() -> {
            try {
                checkGameClockUseCase.checkAllActiveRooms();
            } catch (Exception ignored) {
            }
        }, 1, 1, TimeUnit.SECONDS);
    }

    private void registerRoutes(Javalin javalin) {
        javalin.get("/", ctx -> execute(ctx, input ->
                Operation.Output.json(200, gson.toJson(Map.of(
                        "service", "chess-backend",
                        "status", "UP",
                        "note", "Este es el backend REST/WebSocket. Usa el cliente Swing (FrontendMain) o consulta los endpoints /api/*",
                        "endpoints", List.of(
                                "GET /api/health",
                                "POST /api/auth/register",
                                "POST /api/auth/login",
                                "POST /api/auth/reset-password",
                                "GET /api/auth/me",
                                "GET /api/rooms",
                                "POST /api/rooms",
                                "GET /api/rooms/{id}",
                                "POST /api/rooms/{id}/join",
                                "POST /api/rooms/join-by-code",
                                "POST /api/rooms/{id}/moves",
                                "GET /api/rooms/{id}/history",
                                "POST /api/rooms/{id}/resign",
                                "POST /api/rooms/{id}/draw/offer",
                                "POST /api/rooms/{id}/draw/respond",
                                "POST /api/rooms/{id}/chat",
                                "WS /ws/rooms/{id}?player={usuario}"
                        )
                )))));

        javalin.get("/api/health", ctx -> execute(ctx, input ->
                Operation.Output.json(200, gson.toJson(Map.of("status", "UP", "service", "chess-backend")))));

        // ---- Auth ----
        javalin.post("/api/auth/register", ctx -> execute(ctx, input -> {
            ApiDtos.AuthRequest req = parseBody(input.body(), ApiDtos.AuthRequest.class);
            RegisterUserUseCase.AuthSession session = registerUserUseCase.execute(req.username(), req.password(), req.recoveryWord());
            return Operation.Output.json(201, gson.toJson(new ApiDtos.AuthResponse(session.username(), session.token())));
        }));

        javalin.post("/api/auth/login", ctx -> execute(ctx, input -> {
            ApiDtos.AuthRequest req = parseBody(input.body(), ApiDtos.AuthRequest.class);
            RegisterUserUseCase.AuthSession session = loginUserUseCase.execute(req.username(), req.password());
            return Operation.Output.json(200, gson.toJson(new ApiDtos.AuthResponse(session.username(), session.token())));
        }));

        javalin.post("/api/auth/reset-password", ctx -> execute(ctx, input -> {
            ApiDtos.ResetPasswordRequest req = parseBody(input.body(), ApiDtos.ResetPasswordRequest.class);
            RegisterUserUseCase.AuthSession session = resetPasswordUseCase.execute(
                    req.username(), req.recoveryWord(), req.newPassword());
            return Operation.Output.json(200, gson.toJson(new ApiDtos.AuthResponse(session.username(), session.token())));
        }));

        javalin.get("/api/auth/me", ctx -> execute(ctx, input -> {
            String token = extractBearerToken(ctx)
                    .orElseThrow(() -> new UnauthorizedException("Falta el token de sesión (Authorization: Bearer)"));
            String username = tokenService.resolveUsername(token)
                    .orElseThrow(() -> new UnauthorizedException("Token de sesión inválido o expirado"));
            return Operation.Output.json(200, gson.toJson(Map.of("username", username)));
        }));

        // ---- Rooms & Game ----
        javalin.get("/api/rooms", ctx -> execute(ctx, input -> {
            checkGameClockUseCase.checkAllActiveRooms();
            List<ApiDtos.RoomDto> rooms = listRoomsUseCase.execute().stream()
                    .map(ApiDtos.RoomDto::from)
                    .toList();
            return Operation.Output.json(200, gson.toJson(rooms));
        }));

        javalin.post("/api/rooms", ctx -> execute(ctx, input -> {
            ApiDtos.CreateRoomRequest req = parseBody(input.body(), ApiDtos.CreateRoomRequest.class);
            String actor = resolveActor(ctx, req.player());
            Room room = createRoomUseCase.execute(req.name(), actor, req.initialTimeSeconds(), req.incrementSeconds());
            return Operation.Output.json(201, gson.toJson(ApiDtos.RoomDto.from(room)));
        }));

        javalin.post("/api/rooms/join-by-code", ctx -> execute(ctx, input -> {
            ApiDtos.JoinByCodeRequest req = parseBody(input.body(), ApiDtos.JoinByCodeRequest.class);
            String actor = resolveActor(ctx, req.player());
            Room room = joinRoomUseCase.execute(req.code(), actor, req.spectator());
            return Operation.Output.json(200, gson.toJson(ApiDtos.RoomDto.from(room)));
        }));

        javalin.get("/api/rooms/{id}", ctx -> execute(ctx, input -> {
            Room room = getRoomUseCase.execute(input.pathParam("id"));
            return Operation.Output.json(200, gson.toJson(ApiDtos.RoomDto.from(room)));
        }));

        javalin.post("/api/rooms/{id}/join", ctx -> execute(ctx, input -> {
            ApiDtos.JoinRoomRequest req = parseBody(input.body(), ApiDtos.JoinRoomRequest.class);
            String actor = resolveActor(ctx, req.player());
            Room room = joinRoomUseCase.execute(input.pathParam("id"), actor, req.spectator());
            return Operation.Output.json(200, gson.toJson(ApiDtos.RoomDto.from(room)));
        }));

        javalin.post("/api/rooms/{id}/moves", ctx -> execute(ctx, input -> {
            ApiDtos.MakeMoveRequest req = parseBody(input.body(), ApiDtos.MakeMoveRequest.class);
            String actor = resolveActor(ctx, req.player());
            Room room = makeMoveUseCase.execute(
                    input.pathParam("id"),
                    actor,
                    req.from(),
                    req.to(),
                    req.promotion()
            );
            return Operation.Output.json(200, gson.toJson(ApiDtos.RoomDto.from(room)));
        }));

        javalin.get("/api/rooms/{id}/history", ctx -> execute(ctx, input -> {
            GetGameHistoryUseCase.GameHistory history = getGameHistoryUseCase.execute(input.pathParam("id"));
            return Operation.Output.json(200, gson.toJson(ApiDtos.HistoryDto.from(history)));
        }));

        javalin.post("/api/rooms/{id}/resign", ctx -> execute(ctx, input -> {
            ApiDtos.ResignRequest req = parseBody(input.body(), ApiDtos.ResignRequest.class);
            String actor = resolveActor(ctx, req.player());
            Room room = resignGameUseCase.execute(input.pathParam("id"), actor);
            return Operation.Output.json(200, gson.toJson(ApiDtos.RoomDto.from(room)));
        }));

        javalin.post("/api/rooms/{id}/draw/offer", ctx -> execute(ctx, input -> {
            ApiDtos.DrawOfferRequest req = parseBody(input.body(), ApiDtos.DrawOfferRequest.class);
            String actor = resolveActor(ctx, req.player());
            Room room = drawOfferUseCase.offer(input.pathParam("id"), actor);
            return Operation.Output.json(200, gson.toJson(ApiDtos.RoomDto.from(room)));
        }));

        javalin.post("/api/rooms/{id}/draw/respond", ctx -> execute(ctx, input -> {
            ApiDtos.DrawRespondRequest req = parseBody(input.body(), ApiDtos.DrawRespondRequest.class);
            String actor = resolveActor(ctx, req.player());
            Room room = drawOfferUseCase.respond(input.pathParam("id"), actor, req.accept());
            return Operation.Output.json(200, gson.toJson(ApiDtos.RoomDto.from(room)));
        }));

        javalin.post("/api/rooms/{id}/chat", ctx -> execute(ctx, input -> {
            ApiDtos.ChatRequest req = parseBody(input.body(), ApiDtos.ChatRequest.class);
            String actor = resolveActor(ctx, req.sender());
            Room room = sendChatMessageUseCase.execute(input.pathParam("id"), actor, req.content());
            return Operation.Output.json(200, gson.toJson(ApiDtos.RoomDto.from(room)));
        }));
    }

    private void registerWebSockets(Javalin javalin) {
        javalin.ws("/ws/rooms/{id}", ws -> {
            ws.onConnect(ctx -> {
                ctx.enableAutomaticPings(10, TimeUnit.SECONDS);
                String token = ctx.queryParam("token");
                String player = (token != null && !token.isBlank())
                        ? tokenService.resolveUsername(token).orElse(ctx.queryParam("player"))
                        : ctx.queryParam("player");
                wsPublisher.subscribeRoom(ctx.pathParam("id"), player, ctx);
            });
            ws.onClose(ctx -> wsPublisher.unsubscribeRoom(ctx.pathParam("id"), ctx));
            ws.onError(ctx -> wsPublisher.unsubscribeRoom(ctx.pathParam("id"), ctx));
        });

        javalin.ws("/ws/lobby", ws -> {
            ws.onConnect(ctx -> {
                ctx.enableAutomaticPings(10, TimeUnit.SECONDS);
                wsPublisher.subscribeLobby(ctx);
            });
            ws.onClose(wsPublisher::unsubscribeLobby);
            ws.onError(wsPublisher::unsubscribeLobby);
        });
    }

    private void registerExceptionHandlers(Javalin javalin) {
        javalin.exception(UnauthorizedException.class, (e, ctx) -> writeError(ctx, 401, e));
        javalin.exception(RoomNotFoundException.class, (e, ctx) -> writeError(ctx, 404, e));
        javalin.exception(RoomFullException.class, (e, ctx) -> writeError(ctx, 409, e));
        javalin.exception(UserAlreadyExistsException.class, (e, ctx) -> writeError(ctx, 409, e));
        javalin.exception(InvalidMoveException.class, (e, ctx) -> writeError(ctx, 400, e));
        javalin.exception(ValidationException.class, (e, ctx) -> writeError(ctx, 400, e));
        javalin.exception(IllegalArgumentException.class, (e, ctx) ->
                ctx.status(400).contentType("application/json; charset=utf-8")
                        .result(gson.toJson(new ApiDtos.ErrorDto("BAD_REQUEST", e.getMessage()))));
        javalin.exception(Exception.class, (e, ctx) ->
                ctx.status(500).contentType("application/json; charset=utf-8")
                        .result(gson.toJson(new ApiDtos.ErrorDto("INTERNAL_ERROR", "Error interno del servidor: " + e.getMessage()))));
    }

    /**
     * Resuelve y valida la identidad del usuario:
     * - Si llega Authorization: Bearer, exige token válido y coherencia con el usuario indicado.
     * - Si no llega token, rechaza si la cuenta está registrada o si --auth-required=true.
     */
    private String resolveActor(Context ctx, String requestedPlayer) {
        Optional<String> rawToken = extractBearerToken(ctx);
        if (rawToken.isPresent()) {
            String authenticated = tokenService.resolveUsername(rawToken.get())
                    .orElseThrow(() -> new UnauthorizedException("Token de sesión inválido o expirado"));
            if (requestedPlayer != null && !requestedPlayer.isBlank()
                    && !requestedPlayer.trim().equalsIgnoreCase(authenticated)) {
                throw new UnauthorizedException("El token pertenece a '" + authenticated
                        + "' y no puede actuar como '" + requestedPlayer + "'");
            }
            return authenticated;
        }
        if (authRequired) {
            throw new UnauthorizedException("Es obligatorio iniciar sesión para realizar esta operación");
        }
        if (requestedPlayer != null && !requestedPlayer.isBlank()
                && userRepository.findByUsername(requestedPlayer.trim()).isPresent()) {
            throw new UnauthorizedException("La cuenta '" + requestedPlayer.trim()
                    + "' está registrada; inicia sesión con tu contraseña");
        }
        return requestedPlayer;
    }

    private Optional<String> extractBearerToken(Context ctx) {
        String header = ctx.header("Authorization");
        if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            String token = header.substring(7).trim();
            if (!token.isEmpty()) {
                return Optional.of(token);
            }
        }
        String alt = ctx.header("X-Auth-Token");
        if (alt != null && !alt.isBlank()) {
            return Optional.of(alt.trim());
        }
        return Optional.empty();
    }

    private void writeError(Context ctx, int status, DomainException e) {
        ctx.status(status)
                .contentType("application/json; charset=utf-8")
                .result(gson.toJson(new ApiDtos.ErrorDto(e.code(), e.getMessage())));
    }

    private void execute(Context context, Operation operation) {
        Operation.Output output = operation.execute(new JavalinContextInput(context));
        context.status(output.status())
                .contentType(output.contentType())
                .result(output.result());
    }

    private <T> T parseBody(String body, Class<T> type) {
        if (body == null || body.isBlank()) {
            throw new ValidationException("El cuerpo JSON de la petición no puede estar vacío");
        }
        try {
            T parsed = gson.fromJson(body, type);
            if (parsed == null) {
                throw new ValidationException("Cuerpo JSON inválido");
            }
            return parsed;
        } catch (JsonSyntaxException e) {
            throw new ValidationException("JSON mal formado: " + e.getMessage());
        }
    }
}
