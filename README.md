# Chess Software — Sistema de Salas para Jugar al Ajedrez

[![CI - Build, Test & Hexagonal Check](https://github.com/daniela280704/chess-software/actions/workflows/ci.yml/badge.svg)](https://github.com/daniela280704/chess-software/actions/workflows/ci.yml)

> **Ingeniería del Software II** — Escuela de Ingeniería Informática (ULPGC)  
> Proyecto individual: Arquitectura de sistemas, frontend, backend y arquitectura hexagonal.

---

## 1. Objetivo de la entrega

Desarrollar un sistema distribuido de salas de ajedrez compuesto por **dos aplicaciones independientes y coordinadas** (un **backend** y un **frontend**), compartiendo únicamente un módulo de dominio puro (`chess-core`). El sistema permite:

- Crear salas de ajedrez y poner en contacto a dos usuarios mediante **lista de salas disponibles** o **código de invitación de 6 caracteres** (además de **modo espectador**).
- Jugar partidas en tiempo real con validación autoritativa de reglas en el backend y sincronización bidireccional mediante **HTTP REST + WebSocket**.
- Persistir de forma duradera salas, jugadores, movimientos y chat en **SQLite** (o en ficheros JSON seleccionables por configuración).
- Consultar el **histórico completo** de cualquier partida y reproducirla paso a paso mediante un **Modo Replay interactivo** acompañado de un **evaluador de balance material** y **piezas capturadas**.

---

## 2. Dependencias y versión de JDK

- **JDK:** Java **17** o superior (verificado con OpenJDK Temurin `17.0.21`, compatible con JDK 17/21/26/27).
- **Gestor de compilación:** Apache Maven **3.9+** (o Maven embebido en IntelliJ IDEA).
- **Dependencias principales** (gestionadas en el `pom.xml` raíz):
  - `io.javalin:javalin:6.4.0` — Servidor HTTP REST y WebSocket del backend.
  - `com.google.code.gson:gson:2.11.0` — Serialización JSON en los adaptadores de red y ficheros.
  - `org.xerial:sqlite-jdbc:3.47.1.0` — Persistencia relacional portable en SQLite.
  - `org.slf4j:slf4j-simple:2.0.16` — Trazabilidad y logs de auditoría.
  - `org.junit.jupiter:junit-jupiter:5.11.4` — Pruebas unitarias y de integración (ámbito `test`).
  - `com.formdev:flatlaf:3.5.4` — Look & Feel moderno para Swing en el módulo `frontend`.
  - **Frontend:** utiliza la librería estándar de Java 17 (`javax.swing`, `java.awt.Graphics2D`, `java.net.http.HttpClient` y `java.net.http.WebSocket`) junto a `flatlaf`, `gson` y `chess-core`.

---

## 3. Cómo compilar y ejecutar

### 3.1. Compilar y ejecutar todas las pruebas desde cero

```bash
mvn clean test
```

Para instalar los artefactos locales antes de lanzar backend y frontend desde Maven:

```bash
mvn clean install
```

### 3.2. Ejecutar el Backend (puerto y persistencia configurables)

Por defecto el backend arranca en el puerto **`8080`**, con persistencia **`sqlite`** en la carpeta relativa `./data/chess.db`:

```bash
mvn -pl backend exec:java
```

Opciones de configuración por argumentos CLI o variables de entorno (sin rutas absolutas ni credenciales):

| Parámetro CLI | Variable de entorno | Valor por defecto | Descripción |
| :--- | :--- | :--- | :--- |
| `--port=8080` | `CHESS_PORT` | `8080` | Puerto HTTP y WebSocket del backend |
| `--storage=sqlite` | `CHESS_STORAGE` | `sqlite` | Adaptador de persistencia: `sqlite` o `file` (JSON en disco) |
| `--data-dir=data` | `CHESS_DATA_DIR` | `data` | Carpeta relativa donde se guarda `chess.db` o `rooms/*.json` |
| `--disconnect-timeout=60` | `CHESS_DISCONNECT_TIMEOUT` | `60` | Segundos de gracia tras desconexión antes de victoria automática por abandono |
| `--auth-required=false` | `CHESS_AUTH_REQUIRED` | `false` | Si es `true`, exige sesión autenticada (Bearer token) a todos los usuarios |

Ejemplo arrancando en puerto `9090` con persistencia en ficheros JSON:

```bash
mvn -pl backend exec:java -Dexec.args="--port=9090 --storage=file --data-dir=data"
```

### 3.3. Ejecutar dos Frontends simultáneos (dos jugadores en la misma sala)

En dos terminales independientes (o mediante dos configuraciones de ejecución de `FrontendMain` en IntelliJ IDEA):

**Terminal 1 — Jugador 1 (Blancas):**
```bash
mvn -pl frontend exec:java -Dexec.args="--server=http://localhost:8080 --user=Elena"
```

**Terminal 2 — Jugador 2 (Negras):**
```bash
mvn -pl frontend exec:java -Dexec.args="--server=http://localhost:8080 --user=Marcos"
```

| Parámetro CLI | Variable de entorno | Valor por defecto | Descripción |
| :--- | :--- | :--- | :--- |
| `--server=http://localhost:8080` | `CHESS_SERVER_URL` | `http://localhost:8080` | URL base del backend |
| `--user=Jugador1` | `CHESS_USER` | `Jugador1` | Nombre de usuario inicial en el lobby |

---

## 4. Estructura del repositorio y clases principales

```text
chess-software/
├── .github/workflows/                # CI/CD con GitHub Actions (ci.yml y release.yml)
├── pom.xml                           # POM padre multimódulo (Java 17)
├── .gitignore                        # Ignora target/, .idea/, *.db, data/, binarios
├── docs/screenshots/                 # Capturas reales de la aplicación en ejecución
├── chess-core/                       # Dominio puro y reglas de ajedrez (0 dependencias externas)
│   └── src/main/java/software/ulpgc/chess/core/
│       ├── model/
│       │   ├── board/                # Color, File, Rank, Square, Piece
│       │   ├── Board.java            # Record inmutable con operaciones puras de tablero
│       │   ├── CastlingRight.java    # Enum de derechos de enroque (corto/largo por bando)
│       │   ├── State.java            # Turno, derechos de enroque y casilla en passant
│       │   ├── Position.java         # Board + State + transición inmutable apply(Move)
│       │   ├── Move.java             # Movimiento con notación, promoción y timestamp
│       │   ├── Game.java             # Iterable<Position> (Patrón Iterator con clase interna)
│       │   ├── GameStatus.java       # WAITING, IN_PROGRESS, CHECK, CHECKMATE, STALEMATE, RESIGNED, DRAW, TIMEOUT, ABANDONED
│       │   ├── Player.java           # Modelo de usuario
│       │   ├── ChatMessage.java      # Mensaje de chat de sala
│       │   └── Room.java             # Agregado de sala (código, jugadores, espectadores, partida, chat)
│       └── domain/
│           ├── Rule.java             # Contrato funcional de regla de validación
│           ├── ValidationResult.java # Resultado tipado de validación (válido / motivo de rechazo)
│           ├── MoveValidator.java    # Cadena composable de reglas (Factory Method standard())
│           ├── CheckDetector.java    # Detección de ataques y jaque con Streams
│           ├── DrawDetector.java     # Tablas FIDE: insuficiencia de material, triple repetición y 50 movimientos
│           ├── MaterialEvaluator.java# Evaluador de balance material y capturas (aportación propia)
│           └── rules/                # TurnRule, TargetSquareRule, PieceMovementRule, PathClearRule, KingSafetyRule
├── backend/                          # Aplicación servidor con Arquitectura Hexagonal
│   └── src/main/java/software/ulpgc/chess/backend/
│       ├── architecture/
│       │   ├── Operation.java        # Abstracción genérica Input/Output (Adapter HTTP)
│       │   ├── model/UserAccount.java# Modelo de cuenta registrada (hash PBKDF2 + salt)
│       │   ├── exceptions/           # DomainException, UnauthorizedException, UserAlreadyExistsException, RoomNotFoundException, InvalidMoveException, RoomFullException, ValidationException
│       │   ├── ports/                # RoomRepository, UserRepository, GameStore, RoomSerializer, RoomEventPublisher, PasswordHasher, TokenService
│       │   └── usecases/             # RegisterUser, LoginUser, ResetPassword, CreateRoom, ListRooms, GetRoom, JoinRoom, MakeMove, GetGameHistory, ResignGame, DrawOffer, CheckGameClock, AbandonGame, SendChatMessage
│       └── infrastructure/
│           ├── config/BackendConfig.java
│           ├── BackendMain.java      # Composition Root (Inyección de Dependencias)
│           └── adapters/
│               ├── http/             # JavalinHttpServer, JavalinContextInput, dto/ApiDtos
│               ├── ws/               # WebSocketRoomEventPublisher (Observer + timer de abandono)
│               ├── security/         # Pbkdf2PasswordHasher, InMemoryTokenService
│               ├── serialization/    # GsonRoomSerializer
│               └── persistence/      # SqliteRoomRepository, SqliteUserRepository, FileRoomRepository, FileUserRepository, FileGameStore, LoggingRoomRepositoryDecorator
└── frontend/                         # Cliente Swing con Arquitectura Hexagonal Ligera
    └── src/main/java/software/ulpgc/chess/frontend/
        ├── architecture/
        │   ├── model/FrontendModels.java
        │   ├── ports/                # ChessServicePort, RealtimeEventsPort, ClientObserver, PromotionChooser
        │   ├── commands/UiCommand.java
        │   └── usecases/ChessClientController.java
        └── infrastructure/
            ├── config/FrontendConfig.java
            ├── FrontendMain.java     # Composition Root del frontend
            └── adapters/
                ├── network/          # HttpChessServiceAdapter, WebSocketRealtimeAdapter
                └── ui/               # ChessFrame, AuthPanel, LobbyPanel, HistoryListPanel, BoardPanel, HistoryReplayPanel, ChatPanel, UiTheme
```

---

## 5. Arquitectura de sistemas

El sistema separa de forma estricta las responsabilidades entre **Frontend** (presentación, interacción del usuario, resaltado UX de casillas legales y navegación del Replay), **Backend** (autoridad de reglas, coordinación de salas/turnos, difusión en tiempo real y persistencia) y **Base de Datos** (SQLite o almacén de ficheros JSON). El frontend **nunca** accede directamente a la base de datos y el backend **nunca** depende de Swing ni de clases visuales.

```mermaid
flowchart LR
    subgraph Clients["Clientes (Frontend Swing)"]
        FE1["Frontend Jugador 1\n(Blancas)"]
        FE2["Frontend Jugador 2 / Espectador\n(Negras / Espectador)"]
    end

    subgraph Server["Backend Independiente (Javalin :8080)"]
        HTTP["API HTTP REST\n/api/rooms, /moves, /history, /chat"]
        WS["Canal WebSocket\n/ws/rooms/{id}"]
        CORE["Casos de Uso + Dominio\n(chess-core)"]
    end

    subgraph Storage["Persistencia (intercambiable)"]
        DB[("SQLite\n./data/chess.db")]
        FS[("FileGameStore\n./data/rooms/*.json")]
    end

    FE1 -- "HTTP JSON + WebSocket" --> HTTP
    FE1 -. "Eventos tiempo real" .- WS
    FE2 -- "HTTP JSON + WebSocket" --> HTTP
    FE2 -. "Eventos tiempo real" .- WS

    HTTP --> CORE
    CORE --> WS
    CORE -- "Puerto RoomRepository\n(+ LoggingDecorator)" --> DB
    CORE -. "Alternativa --storage=file" .- FS
```

---

## 6. Arquitectura hexagonal del Backend

El núcleo (`architecture` + `chess-core`) no importa ninguna clase de `io.javalin`, `com.google.gson` ni `java.sql`. Toda dependencia apunta hacia adentro siguiendo el **Principio de Inversión de Dependencias (DIP)**.

```mermaid
flowchart TB
    subgraph InAdapters["Adaptadores de Entrada"]
        JAV["JavalinHttpServer\n+ JavalinContextInput (Adapter)\n+ ApiDtos"]
    end

    subgraph Hexagon["Núcleo Hexagonal (Backend)"]
        OP["Puerto de Entrada:\nOperation / Casos de Uso"]
        UC["CreateRoomUseCase\nJoinRoomUseCase\nMakeMoveUseCase\nGetGameHistoryUseCase\nListRooms / GetRoom / Resign / Chat"]
        DOM["Dominio chess-core\nRoom, Game (Iterable), Board,\nMoveValidator (Rules), MaterialEvaluator"]
        PORTS["Puertos de Salida:\nRoomRepository, GameStore,\nRoomSerializer, RoomEventPublisher"]
    end

    subgraph OutAdapters["Adaptadores de Salida"]
        DEC["LoggingRoomRepositoryDecorator\n(Patrón Decorator)"]
        SQL["SqliteRoomRepository"]
        FIL["FileRoomRepository\n(FileGameStore + GsonRoomSerializer)"]
        WSP["WebSocketRoomEventPublisher\n(Patrón Observer)"]
        FAKE["Dobles de prueba (Tests):\nInMemoryRoomRepository\nRecordingEventPublisher"]
    end

    JAV --> OP --> UC --> DOM
    UC --> PORTS
    DEC -. implementa .-> PORTS
    DEC --> SQL
    DEC --> FIL
    WSP -. implementa .-> PORTS
    FAKE -. sustituye en tests .-> PORTS
```

| Capa | Paquete / Clases concretas | Responsabilidad |
| :--- | :--- | :--- |
| **Dominio** | `chess-core`: `Room`, `Game`, `Board`, `Position`, `Move`, `MoveValidator`, `Rule`, `CheckDetector`, `MaterialEvaluator` | Reglas de ajedrez, estado inmutable de tablero, iterador de posiciones y cálculo de material. |
| **Casos de uso** | `backend.architecture.usecases.*` | Orquestar creación/unión de salas, validación de turnos/jugadas, histórico, rendición y chat. |
| **Puertos de entrada** | `Operation` (`Input`/`Output`) y firmas públicas de cada `*UseCase` | Desacoplar el transporte HTTP de la invocación de negocio. |
| **Puertos de salida** | `RoomRepository`, `GameStore`, `RoomSerializer`, `RoomEventPublisher` | Abstraer persistencia, serialización y difusión de eventos. |
| **Adaptadores** | `JavalinHttpServer`, `JavalinContextInput`, `SqliteRoomRepository`, `FileRoomRepository`, `LoggingRoomRepositoryDecorator`, `WebSocketRoomEventPublisher` | Conectar el hexágono con Javalin, SQLite, disco y WebSocket. |

---

## 7. Arquitectura hexagonal ligera del Frontend

La UI Swing actúa exclusivamente como **adaptador de entrada/visualización**: no construye peticiones HTTP ni manipula sockets directamente, sino que despacha acciones (`UiCommand`) al controlador (`ChessClientController`) y reacciona como `ClientObserver`.

```mermaid
flowchart LR
    subgraph UI["Adaptador de Entrada (UI Swing)"]
        FRAME["ChessFrame (ClientObserver)\nLobbyPanel | BoardPanel\nHistoryReplayPanel | ChatPanel"]
    end

    subgraph FEHex["Núcleo del Frontend"]
        CMD["UiCommand (Command)"]
        CTRL["ChessClientController\n(Casos de uso de interacción\ny estado de Replay)"]
        PORTS["Puertos de Salida:\nChessServicePort\nRealtimeEventsPort"]
    end

    subgraph NetAdapters["Adaptadores de Salida"]
        HTTP["HttpChessServiceAdapter\n(java.net.http.HttpClient)"]
        WS["WebSocketRealtimeAdapter\n(java.net.http.WebSocket)"]
        MOCK["FakeChessServicePort\n(Doble de prueba JUnit)"]
    end

    FRAME -- "Despacha comandos" --> CMD --> CTRL
    CTRL -. "Notifica cambios (Observer)" .-> FRAME
    CTRL --> PORTS
    HTTP -. implementa .-> PORTS
    WS -. implementa .-> PORTS
    MOCK -. sustituye en tests .-> PORTS
```

---

## 8. Contrato de comunicación Frontend ↔ Backend

### 8.1. Endpoints HTTP REST (JSON)

| Método | Ruta | Cuerpo petición (JSON) | Respuesta exitosa | Errores posibles |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/` | — | `200 OK` Índice JSON informativo del servicio y rutas REST/WS | — |
| `GET` | `/api/health` | — | `200 OK` `{"status":"UP","service":"chess-backend"}` | — |
| `POST` | `/api/auth/register` | `{"username":"Elena","password":"...","recoveryWord":"..."}` | `201 Created` `{"username","token"}` | `400`, `409 USER_ALREADY_EXISTS` |
| `POST` | `/api/auth/login` | `{"username":"Elena","password":"..."}` | `200 OK` `{"username","token"}` | `400`, `401 UNAUTHORIZED` |
| `POST` | `/api/auth/reset-password` | `{"username":"Elena","recoveryWord":"...","newPassword":"..."}` | `200 OK` `{"username","token"}` | `400`, `401 UNAUTHORIZED` |
| `GET` | `/api/auth/me` | Header `Authorization: Bearer <token>` | `200 OK` `{"username":"Elena"}` | `401 UNAUTHORIZED` |
| `GET` | `/api/rooms` | — | `200 OK` `[RoomDto, ...]` | — |
| `POST` | `/api/rooms` | `{"name":"Copa ULPGC","player":"Elena","initialTimeSeconds":600,"incrementSeconds":0}` | `201 Created` `RoomDto` | `400 VALIDATION_ERROR`, `401` |
| `GET` | `/api/rooms/{id}` | — | `200 OK` `RoomDto` (acepta UUID o código) | `404 ROOM_NOT_FOUND` |
| `POST` | `/api/rooms/{id}/join` | `{"player":"Marcos","spectator":false}` | `200 OK` `RoomDto` | `400`, `401`, `404`, `409 ROOM_FULL` |
| `POST` | `/api/rooms/join-by-code` | `{"code":"RFQ9KR","player":"Marcos","spectator":false}` | `200 OK` `RoomDto` | `400`, `401`, `404`, `409 ROOM_FULL` |
| `POST` | `/api/rooms/{id}/moves` | `{"player":"Elena","from":"e2","to":"e4","promotion":"Q"}` | `200 OK` `RoomDto` | `400 INVALID_MOVE`, `401`, `404` |
| `GET` | `/api/rooms/{id}/history` | — | `200 OK` `HistoryDto` (pasos reconstruidos + material) | `404 ROOM_NOT_FOUND` |
| `POST` | `/api/rooms/{id}/resign` | `{"player":"Marcos"}` | `200 OK` `RoomDto` | `400 INVALID_MOVE`, `401`, `404` |
| `POST` | `/api/rooms/{id}/draw/offer` | `{"player":"Elena"}` | `200 OK` `RoomDto` | `400 INVALID_MOVE`, `401`, `404` |
| `POST` | `/api/rooms/{id}/draw/respond` | `{"player":"Marcos","accept":true}` | `200 OK` `RoomDto` | `400 INVALID_MOVE`, `401`, `404` |
| `POST` | `/api/rooms/{id}/chat` | `{"sender":"Elena","content":"¡Buena jugada!"}` | `200 OK` `RoomDto` | `400 VALIDATION_ERROR`, `401`, `404` |

**Ejemplo de respuesta de error estructurada (`400 Bad Request`):**
```json
{
  "code": "INVALID_MOVE",
  "message": "El movimiento deja al propio rey en jaque"
}
```

### 8.2. Canal WebSocket en tiempo real

- **Suscripción por sala (usada por el cliente Swing):** `ws://localhost:8080/ws/rooms/{roomId}?player={usuario}`
- **Suscripción global al lobby (expuesta por el backend):** `ws://localhost:8080/ws/lobby` *(disponible para clientes que quieran eventos globales en tiempo real; el cliente Swing actual actualiza la tabla del lobby bajo demanda mediante `GET /api/rooms`)*
- **Formato de evento publicado:**
```json
{
  "type": "MOVE_PLAYED",
  "room": {
    "id": "5102369d-8918-47f5-b885-af664ee49fde",
    "code": "RFQ9KR",
    "name": "Copa Primavera ULPGC",
    "whitePlayer": "Elena",
    "blackPlayer": "Marcos",
    "status": "IN_PROGRESS",
    "turn": "Black",
    "board": { "a1": "R", "e4": "P", "...": "..." },
    "moves": [ { "number": 1, "from": "e2", "to": "e4", "player": "Elena", "notation": "e2-e4" } ],
    "material": { "whitePoints": 39, "blackPoints": 39, "balance": 0, "summary": "Igualado (0)" }
  }
}
```
Tipos de evento emitidos: `ROOM_CREATED`, `PLAYER_JOINED`, `SPECTATOR_JOINED`, `MOVE_PLAYED`, `GAME_RESIGNED`, `DRAW_OFFERED`, `DRAW_ACCEPTED`, `DRAW_DECLINED`, `GAME_TIMEOUT`, `GAME_ABANDONED`, `CHAT_MESSAGE`, `PLAYER_DISCONNECTED` y `PLAYER_RECONNECTED`.

---

## 9. Modelo de datos y persistencia

El modelo de dominio se persiste en **SQLite** mediante 5 tablas normalizadas creadas automáticamente al arrancar (`SqliteRoomRepository` + `SqliteUserRepository`):

- **`users`**: `username` (PK), `password_hash` (PBKDF2WithHmacSHA256), `salt`, `recovery_hash`, `recovery_salt`, `created_at`.
- **`rooms`**: `id` (PK), `code` (UNIQUE, 6 chars), `name`, `white_player`, `black_player`, `status`, `winner`, `result_reason`, `draw_offered_by`, `initial_time_sec`, `increment_sec`, `white_time_ms`, `black_time_ms`, `last_turn_at`, `created_at`, `updated_at`.
- **`moves`**: `(room_id, ply)` (PK compuesta, FK a `rooms`), `from_sq`, `to_sq`, `promotion`, `player`, `notation`, `played_at`.
- **`spectators`**: `(room_id, username)` (PK compuesta, FK a `rooms`).
- **`chat_messages`**: `id` (PK), `room_id` (FK), `sender`, `content`, `sent_at`.

Adicionalmente, si se configura `--storage=file`, se activa `FileRoomRepository` (apoyado en `FileGameStore` + `GsonRoomSerializer`), demostrando la intercambiabilidad total del adaptador de salida sin tocar ningún caso de uso.

---

## 10. Mecanismo para conectar usuarios

El sistema combina **dos mecanismos complementarios** para poner en contacto a los usuarios:

1. **Lista de salas disponibles (Lobby):** muestra en tiempo real todas las salas abiertas (`WAITING`), en curso (`IN_PROGRESS`/`CHECK`) y finalizadas, permitiendo seleccionar una fila y entrar como jugador, como espectador o abrir su histórico.
2. **Código corto de invitación (6 caracteres):** cada sala genera un código único legible (sin caracteres ambiguos como `0/O` o `1/I`, ej. `RFQ9KR`). El creador comparte el código y el segundo usuario se une directamente desde el panel *"Unirse por código"*. Además, la reconexión de un usuario que ya pertenece a la sala es idempotente.

---

## 11. Aportación propia incorporada

Dentro del alcance del proyecto y conectando directamente con los patrones y fundamentos de la asignatura, se han incorporado cuatro mejoras integradas:

1. **Modo Replay interactivo paso a paso (`HistoryReplayPanel` + `GetGameHistoryUseCase`):** reconstruye cada posición de la partida desde el tablero inicial recorriendo `Game implements Iterable<Position>` (**Patrón Iterator**). Permite navegar con controles `|<`, `<`, `>`, `>|` o haciendo clic sobre cualquier jugada del histórico.
2. **Evaluador de balance material y piezas capturadas (`MaterialEvaluator`):** utiliza **Java Streams** sobre el tablero inmutable de cada paso (tanto en directo como durante el Replay) para calcular la puntuación material (`P=1, N=3, B=3, R=5, Q=9`), la ventaja relativa (`+1 Blancas`, `Igualado`, etc.) y la lista de piezas capturadas por cada bando.
3. **Modo Espectador + Chat de sala en tiempo real:** cualquier usuario adicional puede conectarse como espectador a una sala llena y participar en el chat sincronizado por WebSocket y persistido en SQLite.
4. **Decorador de auditoría en persistencia (`LoggingRoomRepositoryDecorator`):** aplica el **Patrón Decorator** sobre `RoomRepository` para registrar cada escritura de estado/jugadas sin acoplar logging a `SqliteRoomRepository` ni a `FileRoomRepository`.

---

## 12. Alineación con fundamentos, principios y patrones de IS2

| Concepto de teoría (IS2) | Aplicación concreta en `chess-software` |
| :--- | :--- |
| **Alta Cohesión y SRP** | Cada regla de ajedrez (`TurnRule`, `TargetSquareRule`, `PieceMovementRule`, `PathClearRule`, `KingSafetyRule`) y cada `*UseCase` tiene una única razón para cambiar. |
| **OCP (Abierto/Cerrado)** | `MoveValidator` acepta una lista extensible de `Rule`; el frontend encapsula acciones mediante `UiCommand`. |
| **LSP y DIP** | Los casos de uso dependen únicamente de `RoomRepository`, `RoomEventPublisher` y `ChessServicePort`, intercambiables por `Sqlite`, `File` o dobles de prueba (`InMemoryRoomRepository`, `FakeChessServicePort`). |
| **Diseño por Contrato** | Interfaces mínimas y predecibles (`Operation`, `Rule`, `ChessServicePort`) con errores explícitos y tipados (`DomainException`). |
| **Patrón Factory Method** | `MoveValidator.standard()`, `Square.of(...)`, `Move.of(...)`, `Room.create(...)`, `BackendConfig.fromArgsAndEnv(...)`. |
| **Patrón Iterator + Clase interna** | `Game implements Iterable<Position>` con clase interna privada `PositionIterator`. |
| **Patrón Observer** | `RoomEventPublisher` / `WebSocketRoomEventPublisher` en backend y `ClientObserver` en frontend (sin referencias circulares). |
| **Patrón Adapter** | `JavalinContextInput` (adapta `Context` de Javalin a `Operation.Input`) y `HttpChessServiceAdapter` / `SqliteRoomRepository`. |
| **Patrón Decorator** | `LoggingRoomRepositoryDecorator` envolviendo cualquier `RoomRepository`. |
| **Patrón Command** | `UiCommand` despachado desde la vista Swing al `ChessClientController`. |
| **Java Streams** | Usados en `CheckDetector`, `MoveValidator`, `MaterialEvaluator`, `File.of`, `Rank.of` y transformaciones de DTOs. |

---

## 13. Capturas obligatorias

Las siguientes capturas han sido obtenidas ejecutando la aplicación Swing real conectada por HTTP + WebSocket a una instancia real del backend Javalin con persistencia SQLite:

### 13.0. Pantalla inicial de acceso (Iniciar sesión, Registrarte, Recuperar contraseña o Invitado)
![Acceso y autenticación](docs/screenshots/00-acceso-cuenta.png)

### 13.1. Lobby, creación de salas y unión por código
![Lobby y salas disponibles](docs/screenshots/01-lobby-salas.png)

### 13.2. Sala activa con dos usuarios, tablero interactivo, resaltado de jugadas legales y chat
![Tablero y partida en directo](docs/screenshots/02-tablero-partida.png)

### 13.3. Consulta del histórico persistido, Modo Replay paso a paso y balance material
![Histórico y modo Replay](docs/screenshots/03-historico-replay.png)

---

## 14. Reglas implementadas y límites conocidos

### Reglas de ajedrez validadas (reglamento completo FIDE + funciones online)
- **Validación autoritativa en backend** (`MoveValidator.standard()` + `DrawDetector`):
  - Control de turno, identidad autenticada y correspondencia usuario ↔ color (un espectador no puede mover).
  - Geometría completa de todas las piezas (peón 1/2 casillas, captura diagonal, captura al paso *en passant*, coronación y **subcoronación a Dama, Torre, Alfil o Caballo** mediante diálogo interactivo en Swing, caballo, alfil, torre, dama, rey y enroque corto/largo verificando derechos, camino libre y casillas no atacadas).
  - Comprobación de trayectoria libre (`PathClearRule`) y seguridad del rey (`KingSafetyRule`).
  - Detección automática de **Jaque (`CHECK`)**, **Jaque Mate (`CHECKMATE`)**, **Ahogado (`STALEMATE`)**, **Tablas FIDE automáticas (`DRAW`)** por **triple repetición**, **regla de los 50 movimientos** e **insuficiencia de material**, **tablas por acuerdo mutuo** (ofertar/aceptar/rechazar), **Rendición (`RESIGNED`)**, **Caída de bandera por reloj (`TIMEOUT`)** y **Abandono tras desconexión prolongada (`ABANDONED`)**.
- **Autenticación y recuperación de contraseña:** registro y login con hash `PBKDF2WithHmacSHA256` + salt aleatorio, tokens `Bearer` y restablecimiento de contraseña mediante palabra clave de recuperación (también cifrada con PBKDF2 + salt; las cuentas registradas están protegidas contra suplantación y puede exigirse sesión a todos con `--auth-required=true`).
- **Responsabilidad del frontend:** usa `MoveValidator` únicamente para resaltar visualmente las casillas destino legales y solicita al usuario la pieza de coronación (`PromotionChooser`); la decisión final, el reloj y el registro corresponden siempre al backend.

### Límites conocidos (documentados explícitamente)
- **Tokens en memoria:** las cuentas se persisten en SQLite/JSON con hash PBKDF2, mientras que los tokens de sesión activos se mantienen en memoria (`InMemoryTokenService`); tras reiniciar el backend los usuarios registrados solo deben volver a iniciar sesión con su contraseña.
- **Concurrencia:** los métodos de persistencia están sincronizados en instancia única de backend; no se plantea escalado horizontal multi-nodo.
- **Reconexión WebSocket:** el servidor envía pings automáticos cada 10 segundos y el cliente reintenta reconectar automáticamente cada 2 segundos ante cortes inesperados; si un jugador activo no reconecta dentro del periodo de gracia (`--disconnect-timeout`, 60 s por defecto), el backend declara automáticamente la victoria del rival por abandono. Además, la interfaz ofrece el botón *«Sincronizar»* por HTTP como respaldo inmediato.

---

## 15. Verificación realizada

La verificación combina **28 pruebas automatizadas JUnit 5** en los tres módulos y ejecución real end-to-end:

| Módulo | Clase de test | Qué verifica |
| :--- | :--- | :--- |
| `chess-core` | `MoveValidatorTest` | Movimientos de apertura, rechazo de turno incorrecto, trayectorias bloqueadas, captura propia, Mate del Pastor (`CHECKMATE`), protección del rey en jaque y enroque corto. |
| `chess-core` | `DrawDetectorTest` | Tablas FIDE automáticas (insuficiencia de material, triple repetición y regla de los 50 movimientos) y control de reloj con incremento y caída de bandera. |
| `chess-core` | `GameIteratorTest` | Reconstrucción secuencial de posiciones mediante `Game implements Iterable<Position>`. |
| `chess-core` | `MaterialEvaluatorTest` | Puntuación inicial (39 vs 39), balance tras captura (+1) y listado de piezas capturadas. |
| `backend` | `RoomUseCasesTest` | Ciclo completo (crear sala, unir por código, sala llena `RoomFullException`, modo espectador, movimientos, histórico, chat, errores `RoomNotFoundException`/`InvalidMoveException` y rendición) **sustituyendo los adaptadores reales por dobles de prueba (`InMemoryRoomRepository` y `RecordingEventPublisher`)**. |
| `backend` | `OnlineFeaturesTest` | Registro/login PBKDF2 + tokens Bearer, tablas por acuerdo (ofrecer/rechazar/aceptar), tablas automáticas por triple repetición, caída de bandera (`TIMEOUT`) y abandono prolongado (`ABANDONED`). |
| `backend` | `PersistenceRestartTest` | **Reinicio real de persistencia:** guarda cuentas, salas, relojes, ofertas de tablas, movimientos y chat en SQLite y ficheros JSON, instancia repositorios nuevos desde cero y verifica que todo se conserva intacto. |
| `backend` | `JavalinIntegrationTest` | Prueba HTTP y WebSocket real contra Javalin arrancado en puerto efímero: `/api/health`, registro/login/protección `401`, creación (`201`), unión por código (`200`), jugada legal (`200`), difusión `MOVE_PLAYED`, `PLAYER_DISCONNECTED`, `PLAYER_RECONNECTED`, `GAME_TIMEOUT`, `GAME_ABANDONED`, tablas por acuerdo, jugada ilegal (`400`), sala inexistente (`404`) e histórico (`200`). |
| `frontend` | `ChessClientControllerTest` | **Sustitución del adaptador de red del frontend por dobles de prueba (`FakeChessServicePort`, `RealtimeEventsPort` stub y `PromotionChooser`)** sin modificar `ChessClientController`: partida completa, Replay paso a paso, alertas de desconexión/reconexión del rival, registro/login/logout, subcoronación a Caballo (`N`) y tablas por acuerdo. |

**Resultado reproducible ejecutando `mvn clean test`:**
```text
Chess Core - Dominio y Reglas ...................... SUCCESS (Tests run: 11, Failures: 0)
Chess Backend - Arquitectura Hexagonal ............. SUCCESS (Tests run: 14, Failures: 0)
Chess Frontend - UI Swing Hexagonal Ligera ......... SUCCESS (Tests run: 3, Failures: 0)
BUILD SUCCESS (28/28 pruebas superadas)
```

---

## 16. Flujo de trabajo GitFlow y CI/CD con GitHub Actions

El repositorio sigue el modelo **GitFlow** acompañado de integración y entrega continua con **GitHub Actions**:

### Ramas GitFlow
- **`main`**: rama principal estable con la versión final evaluable y etiquetas semánticas (`v1.0.0`, etc.).
- **`develop`**: rama de integración continua sobre la que se combinan las nuevas funcionalidades.
- **`feature/*`**: ramas temporales nacidas de `develop` para cada funcionalidad o mejora (integradas mediante `merge --no-ff`).
- **`release/*`**: ramas de preparación de versión desde `develop` hacia `main` y de vuelta a `develop`, cerradas con tag semántico.
- **`hotfix/*`**: ramas de corrección urgente desde `main` integradas tanto en `main` como en `develop`.

### Workflows de GitHub Actions
- **[`.github/workflows/ci.yml`](.github/workflows/ci.yml)**: se ejecuta automáticamente en cada `push` (`main`, `develop`, `feature/**`, `release/**`, `hotfix/**`) y `pull_request` hacia `main` y `develop`:
  1. **`build-and-test`**: compila desde cero los tres módulos con JDK 17 (Temurin) y ejecuta `mvn -B clean verify` (28 pruebas JUnit 5 + publicación de reportes Surefire).
  2. **`architecture-check`**: valida automáticamente las fronteras de la arquitectura hexagonal (sin dependencias cruzadas ni frameworks en `chess-core`, `backend.architecture` o `frontend.architecture`) y comprueba que no existan binarios ni bases de datos rastreadas en Git.
- **[`.github/workflows/release.yml`](.github/workflows/release.yml)**: se dispara al publicar etiquetas semánticas (`v*.*.*`), ejecuta `mvn -B clean package` y crea automáticamente la **GitHub Release** con notas generadas.
