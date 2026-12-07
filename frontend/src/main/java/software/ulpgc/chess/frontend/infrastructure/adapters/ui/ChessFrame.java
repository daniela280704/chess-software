package software.ulpgc.chess.frontend.infrastructure.adapters.ui;

import software.ulpgc.chess.frontend.architecture.model.FrontendModels.HistoryView;
import software.ulpgc.chess.frontend.architecture.model.FrontendModels.RoomView;
import software.ulpgc.chess.frontend.architecture.ports.ClientObserver;
import software.ulpgc.chess.frontend.architecture.usecases.ChessClientController;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * Ventana principal Swing (Adaptador de entrada de UI).
 * Implementa {@link ClientObserver} (Patrón Observer) para refrescar la vista
 * de forma desacoplada y delega todas las acciones al controlador mediante comandos.
 */
public class ChessFrame extends JFrame implements ClientObserver {

    private static final Color BG_DARK = new Color(24, 28, 36);
    private static final Color HEADER_BG = new Color(18, 22, 29);
    private static final Color TEXT_LIGHT = new Color(235, 240, 248);

    private final ChessClientController controller;
    private final JTabbedPane tabs;
    private final LobbyPanel lobbyPanel;
    private final BoardPanel boardPanel;
    private final HistoryReplayPanel historyReplayPanel;
    private final ChatPanel chatPanel;

    private final JLabel headerRoomLabel;
    private final JLabel headerTurnLabel;
    private final JLabel statusBarLabel;
    private final JLabel replayBadgeLabel;
    private final JButton resignBtn;

    public ChessFrame(ChessClientController controller, String serverUrl) {
        super("Chess Software — Sistema de Salas de Ajedrez (" + controller.username() + ")");
        this.controller = controller;
        this.controller.addObserver(this);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1120, 740);
        setMinimumSize(new Dimension(960, 650));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_DARK);
        setLayout(new BorderLayout());

        // ---- Barra superior ----
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(HEADER_BG);
        header.setBorder(new EmptyBorder(10, 16, 10, 16));

        JLabel title = new JLabel("CHESS SOFTWARE  |  Backend: " + serverUrl);
        title.setForeground(new Color(120, 175, 255));
        title.setFont(new Font("SansSerif", Font.BOLD, 14));

        headerRoomLabel = new JLabel("Sin sala seleccionada");
        headerRoomLabel.setForeground(TEXT_LIGHT);
        headerRoomLabel.setFont(new Font("SansSerif", Font.BOLD, 13));

        headerTurnLabel = new JLabel(" ");
        headerTurnLabel.setForeground(new Color(245, 200, 90));
        headerTurnLabel.setFont(new Font("SansSerif", Font.BOLD, 13));

        JPanel rightHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        rightHeader.setOpaque(false);
        rightHeader.add(headerRoomLabel);
        rightHeader.add(headerTurnLabel);

        header.add(title, BorderLayout.WEST);
        header.add(rightHeader, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // ---- Pestañas: Lobby y Sala / Tablero ----
        tabs = new JTabbedPane();
        tabs.setBackground(BG_DARK);
        tabs.setForeground(Color.DARK_GRAY);
        tabs.setFont(new Font("SansSerif", Font.BOLD, 13));

        lobbyPanel = new LobbyPanel(controller);

        // Panel de partida (Tablero + Lateral de histórico/replay + chat)
        JPanel gamePanel = new JPanel(new BorderLayout(14, 14));
        gamePanel.setBackground(BG_DARK);
        gamePanel.setBorder(new EmptyBorder(14, 14, 14, 14));

        boardPanel = new BoardPanel(sq -> controller.dispatch(() -> controller.selectSquare(sq)));

        // Barra de acciones sobre la partida activa
        JPanel gameToolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        gameToolbar.setOpaque(false);

        JButton backLobbyBtn = toolbarButton("← Volver al Lobby", new Color(70, 80, 98));
        backLobbyBtn.addActionListener(e -> {
            controller.dispatch(controller::leaveRoom);
            tabs.setSelectedIndex(0);
        });

        JButton syncBtn = toolbarButton("Sincronizar sala", new Color(56, 118, 198));
        syncBtn.addActionListener(e -> controller.dispatch(controller::refreshActiveRoom));

        resignBtn = toolbarButton("Rendirse", new Color(186, 62, 62));
        resignBtn.addActionListener(e -> controller.dispatch(controller::resign));

        replayBadgeLabel = new JLabel("  MODO REPLAY ACTIVO  ");
        replayBadgeLabel.setOpaque(true);
        replayBadgeLabel.setBackground(new Color(44, 114, 210));
        replayBadgeLabel.setForeground(Color.WHITE);
        replayBadgeLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        replayBadgeLabel.setBorder(new EmptyBorder(5, 10, 5, 10));
        replayBadgeLabel.setVisible(false);

        gameToolbar.add(backLobbyBtn);
        gameToolbar.add(syncBtn);
        gameToolbar.add(resignBtn);
        gameToolbar.add(replayBadgeLabel);

        JPanel boardContainer = new JPanel(new BorderLayout(0, 8));
        boardContainer.setOpaque(false);
        boardContainer.add(gameToolbar, BorderLayout.NORTH);
        boardContainer.add(boardPanel, BorderLayout.CENTER);

        // Columna derecha: Histórico/Replay + Chat
        historyReplayPanel = new HistoryReplayPanel(controller);
        chatPanel = new ChatPanel(controller);

        JSplitPane rightSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, historyReplayPanel, chatPanel);
        rightSplit.setResizeWeight(0.65);
        rightSplit.setDividerSize(6);
        rightSplit.setBorder(null);
        rightSplit.setPreferredSize(new Dimension(380, 600));
        rightSplit.setBackground(BG_DARK);

        gamePanel.add(boardContainer, BorderLayout.CENTER);
        gamePanel.add(rightSplit, BorderLayout.EAST);

        tabs.addTab("Lobby y Salas", lobbyPanel);
        tabs.addTab("Tablero y Partida", gamePanel);
        add(tabs, BorderLayout.CENTER);

        // ---- Barra de estado inferior ----
        statusBarLabel = new JLabel("Listo.");
        statusBarLabel.setOpaque(true);
        statusBarLabel.setBackground(HEADER_BG);
        statusBarLabel.setForeground(new Color(175, 220, 185));
        statusBarLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        statusBarLabel.setBorder(new EmptyBorder(7, 14, 7, 14));
        add(statusBarLabel, BorderLayout.SOUTH);
    }

    public void selectTab(int index) {
        tabs.setSelectedIndex(index);
    }

    @Override
    public void onRoomsUpdated(List<RoomView> rooms) {
        runOnEdt(() -> lobbyPanel.updateRooms(rooms));
    }

    @Override
    public void onActiveRoomUpdated(RoomView room) {
        runOnEdt(() -> {
            setTitle("Chess Software — " + controller.username()
                    + (room != null ? " | Sala " + room.code() + " (" + room.name() + ")" : ""));
            if (room == null) {
                headerRoomLabel.setText("Sin sala seleccionada");
                headerTurnLabel.setText(" ");
                resignBtn.setEnabled(false);
                historyReplayPanel.updateLiveRoom(null);
                chatPanel.updateMessages(List.of());
                boardPanel.updateState(controller.displayedBoard(), null, List.of(), null, false, false);
                return;
            }

            String role = room.isWhite(controller.username()) ? "Blancas"
                    : (room.isBlack(controller.username()) ? "Negras" : "Espectador");

            headerRoomLabel.setText(String.format("Sala: %s  [Código: %s]  |  %s vs %s  |  Rol: %s",
                    room.name(),
                    room.code(),
                    room.whitePlayer(),
                    room.blackPlayer() != null ? room.blackPlayer() : "Esperando rival...",
                    role));

            String statusText = switch (room.status()) {
                case "WAITING" -> "Esperando 2º jugador";
                case "CHECK" -> "JAQUE — Turno: " + translateTurn(room.turn());
                case "CHECKMATE" -> "JAQUE MATE — Ganador: " + room.winner();
                case "STALEMATE" -> "TABLAS POR AHOGADO";
                case "RESIGNED" -> "RENDICIÓN — Ganador: " + room.winner();
                default -> "Turno: " + translateTurn(room.turn());
            };
            headerTurnLabel.setText(statusText);
            resignBtn.setEnabled(!room.isSpectator(controller.username())
                    && ("IN_PROGRESS".equals(room.status()) || "CHECK".equals(room.status())));

            boolean flipped = room.isBlack(controller.username());
            boardPanel.updateState(
                    controller.displayedBoard(),
                    controller.selectedSquare(),
                    controller.highlightedTargets(),
                    controller.displayedLastMove(),
                    flipped,
                    controller.isReplayMode()
            );

            if (!controller.isReplayMode()) {
                historyReplayPanel.updateLiveRoom(room);
            }
            chatPanel.updateMessages(room.chat());
            if (tabs.getSelectedIndex() == 0) {
                tabs.setSelectedIndex(1);
            }
        });
    }

    @Override
    public void onReplayUpdated(HistoryView history, int currentStepIndex, boolean active) {
        runOnEdt(() -> {
            replayBadgeLabel.setVisible(active);
            historyReplayPanel.updateReplay(history, currentStepIndex, active);
            RoomView room = controller.activeRoom();
            boolean flipped = room != null && room.isBlack(controller.username());
            boardPanel.updateState(
                    controller.displayedBoard(),
                    null,
                    List.of(),
                    controller.displayedLastMove(),
                    flipped,
                    active
            );
            if (active) {
                tabs.setSelectedIndex(1);
            }
        });
    }

    @Override
    public void onSelectionChanged() {
        runOnEdt(() -> {
            RoomView room = controller.activeRoom();
            boolean flipped = room != null && room.isBlack(controller.username());
            boardPanel.updateState(
                    controller.displayedBoard(),
                    controller.selectedSquare(),
                    controller.highlightedTargets(),
                    controller.displayedLastMove(),
                    flipped,
                    controller.isReplayMode()
            );
        });
    }

    @Override
    public void onStatusMessage(String message, boolean isError) {
        runOnEdt(() -> {
            statusBarLabel.setText(message);
            statusBarLabel.setForeground(isError ? new Color(255, 130, 130) : new Color(165, 225, 180));
        });
    }

    private String translateTurn(String turn) {
        return "Black".equalsIgnoreCase(turn) ? "Negras" : "Blancas";
    }

    private JButton toolbarButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setBorder(new EmptyBorder(6, 12, 6, 12));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private void runOnEdt(Runnable task) {
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }
}
