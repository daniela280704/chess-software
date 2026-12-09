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
import software.ulpgc.chess.backend.architecture.exceptions.ValidationException;
import software.ulpgc.chess.backend.architecture.usecases.CreateRoomUseCase;
import software.ulpgc.chess.backend.architecture.usecases.GetGameHistoryUseCase;
import software.ulpgc.chess.backend.architecture.usecases.GetRoomUseCase;
import software.ulpgc.chess.backend.architecture.usecases.JoinRoomUseCase;
import software.ulpgc.chess.backend.architecture.usecases.ListRoomsUseCase;
import software.ulpgc.chess.backend.architecture.usecases.MakeMoveUseCase;
import software.ulpgc.chess.backend.architecture.usecases.ResignGameUseCase;
import software.ulpgc.chess.backend.architecture.usecases.SendChatMessageUseCase;
import software.ulpgc.chess.backend.infrastructure.adapters.http.dto.ApiDtos;
import software.ulpgc.chess.backend.infrastructure.adapters.ws.WebSocketRoomEventPublisher;
import software.ulpgc.chess.core.model.Room;

import java.util.List;
import java.util.Map;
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
    private final SendChatMessageUseCase sendChatMessageUseCase;
    private final WebSocketRoomEventPublisher wsPublisher;

    private Javalin app;

    public JavalinHttpServer(
            CreateRoomUseCase createRoomUseCase,
            ListRoomsUseCase listRoomsUseCase,
            GetRoomUseCase getRoomUseCase,
            JoinRoomUseCase joinRoomUseCase,
            MakeMoveUseCase makeMoveUseCase,
            GetGameHistoryUseCase getGameHistoryUseCase,
            ResignGameUseCase resignGameUseCase,
            SendChatMessageUseCase sendChatMessageUseCase,
            WebSocketRoomEventPublisher wsPublisher
    ) {
        this.createRoomUseCase = createRoomUseCase;
        this.listRoomsUseCase = listRoomsUseCase;
        this.getRoomUseCase = getRoomUseCase;
        this.joinRoomUseCase = joinRoomUseCase;
        this.makeMoveUseCase = makeMoveUseCase;
        this.getGameHistoryUseCase = getGameHistoryUseCase;
        this.resignGameUseCase = resignGameUseCase;
        this.sendChatMessageUseCase = sendChatMessageUseCase;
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
        return app.port();
    }

    public void stop() {
        if (app != null) {
            app.stop();
        }
    }

    private void registerRoutes(Javalin javalin) {
        javalin.get("/", ctx -> execute(ctx, input ->
                Operation.Output.json(200, gson.toJson(Map.of(
                        "service", "chess-backend",
                        "status", "UP",
                        "note", "Este es el backend REST/WebSocket. Usa el cliente Swing (FrontendMain) o consulta los endpoints /api/*",
                        "endpoints", List.of(
                                "GET /api/health",
                                "GET /api/rooms",
                                "POST /api/rooms",
                                "GET /api/rooms/{id}",
                                "POST /api/rooms/{id}/join",
                                "POST /api/rooms/join-by-code",
                                "POST /api/rooms/{id}/moves",
                                "GET /api/rooms/{id}/history",
                                "POST /api/rooms/{id}/resign",
                                "POST /api/rooms/{id}/chat",
                                "WS /ws/rooms/{id}"
                        )
                )))));

        javalin.get("/api/health", ctx -> execute(ctx, input ->
                Operation.Output.json(200, gson.toJson(Map.of("status", "UP", "service", "chess-backend")))));

        javalin.get("/api/rooms", ctx -> execute(ctx, input -> {
            List<ApiDtos.RoomDto> rooms = listRoomsUseCase.execute().stream()
                    .map(ApiDtos.RoomDto::from)
                    .toList();
            return Operation.Output.json(200, gson.toJson(rooms));
        }));

        javalin.post("/api/rooms", ctx -> execute(ctx, input -> {
            ApiDtos.CreateRoomRequest req = parseBody(input.body(), ApiDtos.CreateRoomRequest.class);
            Room room = createRoomUseCase.execute(req.name(), req.player());
            return Operation.Output.json(201, gson.toJson(ApiDtos.RoomDto.from(room)));
        }));

        javalin.post("/api/rooms/join-by-code", ctx -> execute(ctx, input -> {
            ApiDtos.JoinByCodeRequest req = parseBody(input.body(), ApiDtos.JoinByCodeRequest.class);
            Room room = joinRoomUseCase.execute(req.code(), req.player(), req.spectator());
            return Operation.Output.json(200, gson.toJson(ApiDtos.RoomDto.from(room)));
        }));

        javalin.get("/api/rooms/{id}", ctx -> execute(ctx, input -> {
            Room room = getRoomUseCase.execute(input.pathParam("id"));
            return Operation.Output.json(200, gson.toJson(ApiDtos.RoomDto.from(room)));
        }));

        javalin.post("/api/rooms/{id}/join", ctx -> execute(ctx, input -> {
            ApiDtos.JoinRoomRequest req = parseBody(input.body(), ApiDtos.JoinRoomRequest.class);
            Room room = joinRoomUseCase.execute(input.pathParam("id"), req.player(), req.spectator());
            return Operation.Output.json(200, gson.toJson(ApiDtos.RoomDto.from(room)));
        }));

        javalin.post("/api/rooms/{id}/moves", ctx -> execute(ctx, input -> {
            ApiDtos.MakeMoveRequest req = parseBody(input.body(), ApiDtos.MakeMoveRequest.class);
            Room room = makeMoveUseCase.execute(
                    input.pathParam("id"),
                    req.player(),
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
            Room room = resignGameUseCase.execute(input.pathParam("id"), req.player());
            return Operation.Output.json(200, gson.toJson(ApiDtos.RoomDto.from(room)));
        }));

        javalin.post("/api/rooms/{id}/chat", ctx -> execute(ctx, input -> {
            ApiDtos.ChatRequest req = parseBody(input.body(), ApiDtos.ChatRequest.class);
            Room room = sendChatMessageUseCase.execute(input.pathParam("id"), req.sender(), req.content());
            return Operation.Output.json(200, gson.toJson(ApiDtos.RoomDto.from(room)));
        }));
    }

    private void registerWebSockets(Javalin javalin) {
        javalin.ws("/ws/rooms/{id}", ws -> {
            ws.onConnect(ctx -> {
                ctx.enableAutomaticPings(10, TimeUnit.SECONDS);
                wsPublisher.subscribeRoom(ctx.pathParam("id"), ctx.queryParam("player"), ctx);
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
        javalin.exception(RoomNotFoundException.class, (e, ctx) -> writeError(ctx, 404, e));
        javalin.exception(RoomFullException.class, (e, ctx) -> writeError(ctx, 409, e));
        javalin.exception(InvalidMoveException.class, (e, ctx) -> writeError(ctx, 400, e));
        javalin.exception(ValidationException.class, (e, ctx) -> writeError(ctx, 400, e));
        javalin.exception(IllegalArgumentException.class, (e, ctx) ->
                ctx.status(400).contentType("application/json; charset=utf-8")
                        .result(gson.toJson(new ApiDtos.ErrorDto("BAD_REQUEST", e.getMessage()))));
        javalin.exception(Exception.class, (e, ctx) ->
                ctx.status(500).contentType("application/json; charset=utf-8")
                        .result(gson.toJson(new ApiDtos.ErrorDto("INTERNAL_ERROR", "Error interno del servidor: " + e.getMessage()))));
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
