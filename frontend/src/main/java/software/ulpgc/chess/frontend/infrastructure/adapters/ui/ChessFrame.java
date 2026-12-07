package software.ulpgc.chess.frontend.infrastructure.adapters.ui;

import software.ulpgc.chess.frontend.architecture.model.FrontendModels.HistoryView;
import software.ulpgc.chess.frontend.architecture.model.FrontendModels.RoomView;
import software.ulpgc.chess.frontend.architecture.ports.ClientObserver;
import software.ulpgc.chess.frontend.architecture.usecases.ChessClientController;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;

/**
 * Ventana principal Swing completamente responsiva (Adaptador de entrada de UI).
 * - Se dimensiona dinámicamente respecto a la resolución de pantalla del usuario.
 * - Cabecera en 2 filas limpias para evitar solapamientos en cualquier ancho.
 * - Alterna automáticamente entre layout horizontal (pantalla completa/ancha)
 *   y layout vertical (media pantalla / ventanas estrechas).
 */
public class ChessFrame extends JFrame implements ClientObserver {

    private final ChessClientController controller;
    private final JTabbedPane tabs;
    private final LobbyPanel lobbyPanel;
    private final BoardPanel boardPanel;
    private final HistoryReplayPanel historyReplayPanel;
    private final ChatPanel chatPanel;

    private final JSplitPane mainSplit;
    private final JSplitPane sideSplit;

    private final JLabel headerRoomLabel;
    private final JLabel headerTurnBadge;
    private final JLabel statusBarLabel;
    private final JLabel replayBadgeLabel;
    private final JButton resignBtn;

    private boolean verticalLayout = false;

    public ChessFrame(ChessClientController controller, String serverUrl) {
        super("Chess Software — Sistema de Salas de Ajedrez (" + controller.username() + ")");
        this.controller = controller;
        this.controller.addObserver(this);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Tamaño inicial adaptable a la resolución real del monitor
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int initialW = Math.max(760, Math.min(1160, (int) (screen.width * 0.78)));
        int initialH = Math.max(600, Math.min(760, (int) (screen.height * 0.82)));
        setSize(initialW, initialH);
        setMinimumSize(new Dimension(560, 500));
        setLocationRelativeTo(null);
        getContentPane().setBackground(UiTheme.BG_CANVAS);
        setLayout(new BorderLayout());

        // ---- Barra superior responsiva en 2 filas (nunca se solapa) ----
        JPanel header = new JPanel(new GridLayout(2, 1, 0, 4));
        header.setBackground(UiTheme.BG_HEADER);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER_SUBTLE),
                new EmptyBorder(8, 14, 8, 14)
        ));

        JPanel row1 = new JPanel(new BorderLayout(8, 0));
        row1.setOpaque(false);
        JLabel brand = new JLabel("CHESS SOFTWARE");
        brand.setForeground(UiTheme.ACCENT_BRAND);
        brand.setFont(new Font("SansSerif", Font.BOLD, 15));

        JLabel serverBadge = new JLabel("Servidor: " + serverUrl);
        serverBadge.setForeground(UiTheme.TEXT_MUTED);
        serverBadge.setFont(new Font("SansSerif", Font.PLAIN, 12));

        row1.add(brand, BorderLayout.WEST);
        row1.add(serverBadge, BorderLayout.EAST);

        JPanel row2 = new JPanel(new BorderLayout(10, 0));
        row2.setOpaque(false);
        headerRoomLabel = new JLabel("Sin sala seleccionada — Crea una sala o únete desde el Lobby");
        headerRoomLabel.setForeground(UiTheme.TEXT_PRIMARY);
        headerRoomLabel.setFont(new Font("SansSerif", Font.BOLD, 12));

        headerTurnBadge = new JLabel(" ");
        headerTurnBadge.setOpaque(true);
        headerTurnBadge.setBackground(UiTheme.BADGE_TURN_BG);
        headerTurnBadge.setForeground(UiTheme.BADGE_TURN_FG);
        headerTurnBadge.setFont(new Font("SansSerif", Font.BOLD, 12));
        headerTurnBadge.setBorder(new EmptyBorder(3, 10, 3, 10));
        headerTurnBadge.setVisible(false);

        row2.add(headerRoomLabel, BorderLayout.CENTER);
        row2.add(headerTurnBadge, BorderLayout.EAST);

        header.add(row1);
        header.add(row2);
        add(header, BorderLayout.NORTH);

        // ---- Pestañas: Lobby y Sala / Tablero ----
        tabs = new JTabbedPane();
        tabs.setBackground(UiTheme.BG_CARD);
        tabs.setForeground(UiTheme.TEXT_PRIMARY);
        tabs.setFont(new Font("SansSerif", Font.BOLD, 12));

        lobbyPanel = new LobbyPanel(controller);

        // Panel de partida adaptable
        JPanel gamePanel = new JPanel(new BorderLayout());
        gamePanel.setBackground(UiTheme.BG_CANVAS);
        gamePanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        boardPanel = new BoardPanel(sq -> controller.dispatch(() -> controller.selectSquare(sq)));

        // Barra de acciones con WrapLayout (los botones bajan de línea si falta ancho)
        JPanel gameToolbar = new JPanel(new UiTheme.WrapLayout(FlowLayout.LEFT, 8, 4));
        gameToolbar.setOpaque(false);

        JButton backLobbyBtn = UiTheme.createButton("← Lobby", UiTheme.ACCENT_SLATE);
        backLobbyBtn.addActionListener(e -> {
            controller.dispatch(controller::leaveRoom);
            tabs.setSelectedIndex(0);
        });

        JButton syncBtn = UiTheme.createButton("Sincronizar", UiTheme.ACCENT_INDIGO);
        syncBtn.addActionListener(e -> controller.dispatch(controller::refreshActiveRoom));

        resignBtn = UiTheme.createButton("Rendirse", UiTheme.ACCENT_ROSE);
        resignBtn.addActionListener(e -> controller.dispatch(controller::resign));

        replayBadgeLabel = new JLabel("  MODO REPLAY  ");
        replayBadgeLabel.setOpaque(true);
        replayBadgeLabel.setBackground(UiTheme.ACCENT_INDIGO);
        replayBadgeLabel.setForeground(Color.WHITE);
        replayBadgeLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        replayBadgeLabel.setBorder(new EmptyBorder(6, 10, 6, 10));
        replayBadgeLabel.setVisible(false);

        gameToolbar.add(backLobbyBtn);
        gameToolbar.add(syncBtn);
        gameToolbar.add(resignBtn);
        gameToolbar.add(replayBadgeLabel);

        JPanel boardContainer = new JPanel(new BorderLayout(0, 6));
        boardContainer.setOpaque(false);
        boardContainer.setMinimumSize(new Dimension(280, 300));
        boardContainer.add(gameToolbar, BorderLayout.NORTH);
        boardContainer.add(boardPanel, BorderLayout.CENTER);

        // Panel secundario: Histórico/Replay + Chat
        historyReplayPanel = new HistoryReplayPanel(controller);
        chatPanel = new ChatPanel(controller);

        sideSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, historyReplayPanel, chatPanel);
        sideSplit.setResizeWeight(0.65);
        sideSplit.setDividerSize(6);
        sideSplit.setBorder(null);
        sideSplit.setBackground(UiTheme.BG_CANVAS);

        mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, boardContainer, sideSplit);
        mainSplit.setResizeWeight(0.64);
        mainSplit.setDividerSize(8);
        mainSplit.setBorder(null);
        mainSplit.setBackground(UiTheme.BG_CANVAS);
        mainSplit.setContinuousLayout(true);

        gamePanel.add(mainSplit, BorderLayout.CENTER);

        // Listener responsivo para alternar horizontal <-> vertical según el ancho de ventana
        gamePanel.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyResponsiveGameLayout(gamePanel.getWidth(), gamePanel.getHeight());
            }
        });

        tabs.addTab("Lobby y Salas", lobbyPanel);
        tabs.addTab("Tablero y Partida", gamePanel);
        add(tabs, BorderLayout.CENTER);

        // ---- Barra de estado inferior ----
        statusBarLabel = new JLabel("Listo.");
        statusBarLabel.setOpaque(true);
        statusBarLabel.setBackground(UiTheme.BG_HEADER);
        statusBarLabel.setForeground(UiTheme.STATUS_OK);
        statusBarLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        statusBarLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER_SUBTLE),
                new EmptyBorder(6, 14, 6, 14)
        ));
        add(statusBarLabel, BorderLayout.SOUTH);
    }

    private void applyResponsiveGameLayout(int width, int height) {
        if (width <= 0 || height <= 0) return;
        boolean shouldBeVertical = width < 820;
        if (shouldBeVertical != verticalLayout) {
            verticalLayout = shouldBeVertical;
            if (verticalLayout) {
                mainSplit.setOrientation(JSplitPane.VERTICAL_SPLIT);
                mainSplit.setResizeWeight(0.60);
                sideSplit.setOrientation(JSplitPane.HORIZONTAL_SPLIT);
                sideSplit.setResizeWeight(0.55);
                SwingUtilities.invokeLater(() -> {
                    mainSplit.setDividerLocation((int) (height * 0.60));
                    sideSplit.setDividerLocation((int) (width * 0.55));
                });
            } else {
                mainSplit.setOrientation(JSplitPane.HORIZONTAL_SPLIT);
                mainSplit.setResizeWeight(0.64);
                sideSplit.setOrientation(JSplitPane.VERTICAL_SPLIT);
                sideSplit.setResizeWeight(0.65);
                SwingUtilities.invokeLater(() -> {
                    mainSplit.setDividerLocation((int) (width * 0.64));
                    sideSplit.setDividerLocation((int) (height * 0.62));
                });
            }
            revalidate();
            repaint();
        }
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
                headerRoomLabel.setText("Sin sala seleccionada — Crea una sala o únete desde el Lobby");
                headerTurnBadge.setVisible(false);
                resignBtn.setEnabled(false);
                historyReplayPanel.updateLiveRoom(null);
                chatPanel.updateMessages(List.of());
                boardPanel.updateState(controller.displayedBoard(), null, List.of(), null, false, false);
                return;
            }

            String role = room.isWhite(controller.username()) ? "Blancas"
                    : (room.isBlack(controller.username()) ? "Negras" : "Espectador");

            headerRoomLabel.setText(String.format("Sala: %s  [Código: %s]  •  %s vs %s  •  Rol: %s",
                    room.name(),
                    room.code(),
                    room.whitePlayer(),
                    room.blackPlayer() != null ? room.blackPlayer() : "Esperando rival...",
                    role));

            String statusText = switch (room.status()) {
                case "WAITING" -> "Esperando rival";
                case "CHECK" -> "JAQUE • Turno: " + translateTurn(room.turn());
                case "CHECKMATE" -> "JAQUE MATE • Gana " + room.winner();
                case "STALEMATE" -> "TABLAS (Ahogado)";
                case "RESIGNED" -> "RENDICIÓN • Gana " + room.winner();
                default -> "Turno: " + translateTurn(room.turn());
            };
            headerTurnBadge.setText(statusText);
            headerTurnBadge.setBackground(switch (room.status()) {
                case "CHECK", "CHECKMATE" -> UiTheme.ACCENT_ROSE;
                case "WAITING" -> UiTheme.ACCENT_SLATE;
                default -> UiTheme.BADGE_TURN_BG;
            });
            headerTurnBadge.setForeground("CHECK".equals(room.status()) || "CHECKMATE".equals(room.status()) || "WAITING".equals(room.status())
                    ? Color.WHITE : UiTheme.BADGE_TURN_FG);
            headerTurnBadge.setVisible(true);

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
            statusBarLabel.setForeground(isError ? UiTheme.STATUS_ERR : UiTheme.STATUS_OK);
        });
    }

    private String translateTurn(String turn) {
        return "Black".equalsIgnoreCase(turn) ? "Negras" : "Blancas";
    }

    private void runOnEdt(Runnable task) {
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }
}
