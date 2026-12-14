package software.ulpgc.chess.frontend;

import software.ulpgc.chess.core.model.board.Square;
import software.ulpgc.chess.frontend.architecture.ports.ChessServicePort;
import software.ulpgc.chess.frontend.architecture.ports.RealtimeEventsPort;
import software.ulpgc.chess.frontend.architecture.usecases.ChessClientController;
import software.ulpgc.chess.frontend.infrastructure.adapters.network.HttpChessServiceAdapter;
import software.ulpgc.chess.frontend.infrastructure.adapters.network.WebSocketRealtimeAdapter;
import software.ulpgc.chess.frontend.infrastructure.adapters.ui.ChessFrame;
import software.ulpgc.chess.frontend.infrastructure.adapters.ui.UiTheme;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Utilidad reproducible para generar las capturas reales del README
 * ejecutando la interfaz Swing contra un backend HTTP/WebSocket real.
 */
public class UiScreenshotCapture {

    public static void main(String[] args) throws Exception {
        String serverUrl = args.length > 0 ? args[0] : "http://localhost:8080";
        String wsUrl = serverUrl.replace("http://", "ws://");
        Path outDir = Path.of(args.length > 1 ? args[1] : "docs/screenshots");
        String displayUrl = args.length > 2 ? args[2] : serverUrl;
        Files.createDirectories(outDir);

        ChessServicePort http1 = new HttpChessServiceAdapter(serverUrl);
        ChessServicePort http2 = new HttpChessServiceAdapter(serverUrl);
        RealtimeEventsPort ws1 = new WebSocketRealtimeAdapter(wsUrl);
        RealtimeEventsPort ws2 = new WebSocketRealtimeAdapter(wsUrl);

        ChessClientController alice = new ChessClientController(http1, ws1, "Elena");
        ChessClientController bob = new ChessClientController(http2, ws2, "Marcos");

        // Autenticar cuentas reales con PBKDF2 + Bearer token
        alice.register("Elena", "ajedrez2026");
        bob.register("Marcos", "ajedrez2026");

        // Preparar dos salas reales en el backend (una en curso 10+0 y otra en espera 5+0)
        alice.createRoom("Copa Primavera ULPGC", 600L, 0L);
        String room1Code = alice.activeRoom().code();
        bob.joinRoomByCode(room1Code, false);

        // Jugar varias jugadas reales incluyendo capturas y chat
        alice.refreshActiveRoom();
        alice.makeMove("e2", "e4", null);
        bob.refreshActiveRoom();
        bob.makeMove("e7", "e5", null);
        alice.refreshActiveRoom();
        alice.makeMove("g1", "f3", null);
        bob.refreshActiveRoom();
        bob.makeMove("d7", "d5", null);
        alice.refreshActiveRoom();
        alice.makeMove("e4", "d5", null);
        bob.refreshActiveRoom();
        bob.makeMove("d8", "d5", null);
        alice.refreshActiveRoom();
        alice.makeMove("b1", "c3", null);
        alice.sendChat("Buena apertura, ¡atacando tu dama en d5!");
        bob.refreshActiveRoom();
        bob.sendChat("¡Buen golpe! Voy a retirarla a a5.");
        bob.makeMove("d5", "a5", null);

        // Segunda sala abierta para enriquecer la tabla del lobby
        new HttpChessServiceAdapter(serverUrl).createRoom("Partida Rápida IS2", "Laura", 300L, 0L);

        // Renderizar la ventana real en EDT y guardar capturas PNG
        ChessFrame[] holder = new ChessFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            UiTheme.applyLookAndFeel();
            ChessFrame frame = new ChessFrame(alice, displayUrl);
            holder[0] = frame;
            frame.onAuthChanged(alice.username(), alice.isAuthenticated());
            frame.setSize(1200, 760);
            frame.setLocation(-2000, -2000); // fuera de pantalla si hay entorno gráfico
            frame.setVisible(true);

            // 0. Captura de la pantalla inicial de acceso (Iniciar sesión / Registrarte / Invitado)
            frame.selectTab(-1);
            layoutAndSave(frame, outDir.resolve("00-acceso-cuenta.png").toFile());

            // 1. Captura del Lobby con salas disponibles
            alice.refreshRooms();
            frame.onRoomsUpdated(alice.rooms());
            frame.selectTab(0);
            layoutAndSave(frame, outDir.resolve("01-lobby-salas.png").toFile());

            // 2. Captura de la Sala activa y Tablero en partida (seleccionando alfil f1 para mostrar casillas legales)
            alice.refreshActiveRoom();
            frame.onActiveRoomUpdated(alice.activeRoom());
            alice.selectSquare(Square.of("f1"));
            frame.onSelectionChanged();
            frame.onStatusMessage("Conectado en tiempo real (WebSocket) — Marcos jugó Qd5-a5", false);
            frame.selectTab(1);
            layoutAndSave(frame, outDir.resolve("02-tablero-partida.png").toFile());

            // 3. Captura del Histórico y Modo Replay paso a paso (en la jugada 5: e4xd5)
            alice.openHistoryReplay(alice.activeRoom().id());
            alice.setReplayIndex(5);
            frame.onReplayUpdated(alice.activeHistory(), alice.replayIndex(), true);
            layoutAndSave(frame, outDir.resolve("03-historico-replay.png").toFile());
        });

        // Opcional: captura en tamaño reducido (920x640) para verificación responsive real con eventos EDT
        if (args.length > 3 && !args[3].isBlank()) {
            Path compactDir = Path.of(args[3]);
            Files.createDirectories(compactDir);
            SwingUtilities.invokeAndWait(() -> {
                holder[0].setSize(920, 640);
                holder[0].selectTab(0);
            });
            Thread.sleep(200);
            SwingUtilities.invokeAndWait(() -> layoutAndSave(holder[0], compactDir.resolve("compact-lobby.png").toFile()));

            SwingUtilities.invokeAndWait(() -> holder[0].selectTab(1));
            Thread.sleep(150);
            SwingUtilities.invokeAndWait(() -> layoutAndSave(holder[0], compactDir.resolve("compact-game.png").toFile()));

            SwingUtilities.invokeAndWait(() -> holder[0].selectTab(2));
            Thread.sleep(150);
            SwingUtilities.invokeAndWait(() -> layoutAndSave(holder[0], compactDir.resolve("compact-history.png").toFile()));
        }

        SwingUtilities.invokeAndWait(() -> holder[0].dispose());

        ws1.unsubscribe();
        ws2.unsubscribe();
        System.out.println("Capturas generadas correctamente en " + outDir.toAbsolutePath());
        System.exit(0);
    }

    private static void layoutAndSave(ChessFrame frame, File outputFile) {
        try {
            frame.validate();
            frame.doLayout();
            BufferedImage image = new BufferedImage(frame.getWidth(), frame.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = image.createGraphics();
            frame.paint(g2);
            g2.dispose();
            ImageIO.write(image, "png", outputFile);
        } catch (Exception e) {
            throw new RuntimeException("Error guardando captura " + outputFile, e);
        }
    }
}
