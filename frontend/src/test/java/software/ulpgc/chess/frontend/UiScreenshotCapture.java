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
 * Reproducible utility to generate real README screenshots
 * by running the Swing UI against a live HTTP/WebSocket backend.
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

        // Authenticate real accounts with PBKDF2 + Bearer token
        alice.register("Elena", "chess2026");
        bob.register("Marcos", "chess2026");

        // Prepare two real rooms on the backend (one live 10+0 and one waiting 5+0)
        alice.createRoom("ULPGC Spring Cup", 600L, 0L);
        String room1Code = alice.activeRoom().code();
        bob.joinRoomByCode(room1Code, false);

        // Play several real moves including captures and chat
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
        alice.sendChat("Nice opening, attacking your queen on d5!");
        bob.refreshActiveRoom();
        bob.sendChat("Good move! Retreating to a5.");
        bob.makeMove("d5", "a5", null);

        // Second open room to enrich the lobby table
        new HttpChessServiceAdapter(serverUrl).createRoom("Quick Match IS2", "Laura", 300L, 0L);

        // Render the real window on the EDT and save PNG screenshots
        ChessFrame[] holder = new ChessFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            UiTheme.applyLookAndFeel();
            ChessFrame frame = new ChessFrame(alice, displayUrl);
            holder[0] = frame;
            frame.onAuthChanged(alice.username(), alice.isAuthenticated());
            frame.setSize(1200, 760);
            frame.setLocation(-2000, -2000); // off-screen when a graphical environment is present
            frame.setVisible(true);

            // 0. Screenshot of the initial Sign In screen (Sign in / Sign up / Guest)
            frame.selectTab(-1);
            layoutAndSave(frame, outDir.resolve("00-acceso-cuenta.png").toFile());

            // 1. Screenshot of the Lobby with available rooms
            alice.refreshRooms();
            frame.onRoomsUpdated(alice.rooms());
            frame.selectTab(0);
            layoutAndSave(frame, outDir.resolve("01-lobby-salas.png").toFile());

            // 2. Screenshot of the active Room and live Board (selecting f1 bishop to show legal targets)
            alice.refreshActiveRoom();
            frame.onActiveRoomUpdated(alice.activeRoom());
            alice.selectSquare(Square.of("f1"));
            frame.onSelectionChanged();
            frame.onStatusMessage("Connected in real time (WebSocket) — Marcos played Qd5-a5", false);
            frame.selectTab(1);
            layoutAndSave(frame, outDir.resolve("02-tablero-partida.png").toFile());

            // 3. Screenshot of History and step-by-step Replay Mode (at move 5: e4xd5)
            alice.openHistoryReplay(alice.activeRoom().id());
            alice.setReplayIndex(5);
            frame.onReplayUpdated(alice.activeHistory(), alice.replayIndex(), true);
            layoutAndSave(frame, outDir.resolve("03-historico-replay.png").toFile());
        });

        // Optional: capture at compact size (920x640) for real responsive verification with EDT events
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
        System.out.println("Screenshots generated successfully in " + outDir.toAbsolutePath());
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
            throw new RuntimeException("Error saving screenshot " + outputFile, e);
        }
    }
}
