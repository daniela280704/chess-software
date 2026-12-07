package software.ulpgc.chess.frontend.infrastructure;

import software.ulpgc.chess.frontend.architecture.ports.ChessServicePort;
import software.ulpgc.chess.frontend.architecture.ports.RealtimeEventsPort;
import software.ulpgc.chess.frontend.architecture.usecases.ChessClientController;
import software.ulpgc.chess.frontend.infrastructure.adapters.network.HttpChessServiceAdapter;
import software.ulpgc.chess.frontend.infrastructure.adapters.network.WebSocketRealtimeAdapter;
import software.ulpgc.chess.frontend.infrastructure.adapters.ui.ChessFrame;
import software.ulpgc.chess.frontend.infrastructure.config.FrontendConfig;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Composition Root del frontend: inyecta los adaptadores HTTP/WebSocket en el controlador
 * y arranca la interfaz gráfica Swing.
 */
public class FrontendMain {

    public static void main(String[] args) {
        FrontendConfig config = FrontendConfig.fromArgsAndEnv(args);

        ChessServicePort serviceAdapter = new HttpChessServiceAdapter(config.serverUrl());
        RealtimeEventsPort realtimeAdapter = new WebSocketRealtimeAdapter(config.wsBaseUrl());
        ChessClientController controller = new ChessClientController(serviceAdapter, realtimeAdapter, config.username());

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            ChessFrame frame = new ChessFrame(controller, config.serverUrl());
            frame.setVisible(true);
            controller.refreshRooms();
        });
    }
}
