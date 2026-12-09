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
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;

/**
 * Ventana principal moderna y completamente responsiva.
 * Sustituye el JTabbedPane clásico por una barra de navegación tipo píldora (segmented control)
 * integrada en una cabecera limpia con insignias redondeadas y layout adaptable.
 */
public class ChessFrame extends JFrame implements ClientObserver {

    private static final String CARD_LOBBY = "LOBBY";
    private static final String CARD_GAME = "GAME";

    private final ChessClientController controller;
    private final CardLayout cardLayout;
    private final JPanel contentCards;
    private final UiTheme.ModernButton navLobbyBtn;
    private final UiTheme.ModernButton navGameBtn;

    private final LobbyPanel lobbyPanel;
    private final BoardPanel boardPanel;
    private final HistoryReplayPanel historyReplayPanel;
    private final ChatPanel chatPanel;

    private final JSplitPane mainSplit;
    private final JSplitPane sideSplit;

    private final JLabel headerRoomLabel;
    private final UiTheme.PillBadge headerTurnBadge;
    private final UiTheme.PillBadge replayBadge;
    private final JLabel statusBarLabel;
    private final UiTheme.ModernButton resignBtn;

    private String currentCard = CARD_LOBBY;
    private boolean verticalLayout = false;

    public ChessFrame(ChessClientController controller, String serverUrl) {
        super("Chess Software — Sistema de Salas de Ajedrez (" + controller.username() + ")");
        this.controller = controller;
        this.controller.addObserver(this);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                controller.shutdown();
            }
        });

        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int initialW = Math.max(760, Math.min(1180, (int) (screen.width * 0.78)));
        int initialH = Math.max(600, Math.min(770, (int) (screen.height * 0.82)));
        setSize(initialW, initialH);
        setMinimumSize(new Dimension(560, 500));
        setLocationRelativeTo(null);
        getContentPane().setBackground(UiTheme.BG_CANVAS);
        setLayout(new BorderLayout());

        // ---- Cabecera moderna limpia en 2 filas ----
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setBackground(UiTheme.BG_HEADER);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER_SUBTLE),
                new EmptyBorder(11, 18, 11, 18)
        ));

        // Fila 1: Marca + Navegación moderna tipo píldora + Servidor
        JPanel topRow = new JPanel(new BorderLayout(12, 0));
        topRow.setOpaque(false);

        JLabel brand = new JLabel("Chess Software", UiTheme.createCrownIcon(UiTheme.ACCENT_BRAND, 20), SwingConstants.LEFT);
        brand.setIconTextGap(9);
        brand.setForeground(UiTheme.ACCENT_BRAND);
        brand.setFont(UiTheme.font(Font.BOLD, 16));

        // Segmented Control moderno para alternar Lobby <-> Tablero
        UiTheme.RoundedPanel navSwitch = new UiTheme.RoundedPanel(12, UiTheme.BG_CANVAS, UiTheme.BORDER_SUBTLE, false);
        navSwitch.setLayout(new GridLayout(1, 2, 4, 0));
        navSwitch.setBorder(new EmptyBorder(3, 3, 3, 3));

        navLobbyBtn = UiTheme.createSoftButton("Lobby y Salas", UiTheme.BG_CARD, UiTheme.TEXT_PRIMARY);
        navGameBtn = UiTheme.createSoftButton("Tablero y Partida", UiTheme.BG_CANVAS, UiTheme.TEXT_SECONDARY);
        navLobbyBtn.setBorder(new EmptyBorder(6, 14, 6, 14));
        navGameBtn.setBorder(new EmptyBorder(6, 14, 6, 14));
        navLobbyBtn.addActionListener(e -> showCard(CARD_LOBBY));
        navGameBtn.addActionListener(e -> showCard(CARD_GAME));
        navSwitch.add(navLobbyBtn);
        navSwitch.add(navGameBtn);

        JPanel navWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        navWrap.setOpaque(false);
        navWrap.add(navSwitch);

        JLabel serverLabel = new JLabel(serverUrl.replace("http://", ""));
        serverLabel.setForeground(UiTheme.TEXT_MUTED);
        serverLabel.setFont(UiTheme.font(Font.PLAIN, 12));

        topRow.add(brand, BorderLayout.WEST);
        topRow.add(navWrap, BorderLayout.CENTER);
        topRow.add(serverLabel, BorderLayout.EAST);

        // Fila 2: Contexto de sala activa + Insignia de turno
        JPanel infoRow = new JPanel(new BorderLayout(10, 0));
        infoRow.setOpaque(false);

        headerRoomLabel = new JLabel("Sin sala activa — Crea una sala nueva o únete por código");
        headerRoomLabel.setForeground(UiTheme.TEXT_SECONDARY);
        headerRoomLabel.setFont(UiTheme.font(Font.PLAIN, 12));

        headerTurnBadge = UiTheme.createBadge(" ", UiTheme.BADGE_TURN_BG, UiTheme.BADGE_TURN_FG);
        headerTurnBadge.setVisible(false);

        infoRow.add(headerRoomLabel, BorderLayout.CENTER);
        infoRow.add(headerTurnBadge, BorderLayout.EAST);

        header.add(topRow, BorderLayout.NORTH);
        header.add(infoRow, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        // ---- Vistas principales mediante CardLayout ----
        cardLayout = new CardLayout();
        contentCards = new JPanel(cardLayout);
        contentCards.setBackground(UiTheme.BG_CANVAS);

        lobbyPanel = new LobbyPanel(controller);

        // Vista de partida
        JPanel gamePanel = new JPanel(new BorderLayout());
        gamePanel.setBackground(UiTheme.BG_CANVAS);
        gamePanel.setBorder(new EmptyBorder(12, 16, 12, 16));

        boardPanel = new BoardPanel(sq -> controller.dispatch(() -> controller.selectSquare(sq)));

        JPanel gameToolbar = new JPanel(new UiTheme.WrapLayout(FlowLayout.LEFT, 8, 4));
        gameToolbar.setOpaque(false);

        UiTheme.ModernButton backLobbyBtn = UiTheme.createSoftButton("← Lobby", UiTheme.BG_CARD, UiTheme.TEXT_PRIMARY);
        backLobbyBtn.addActionListener(e -> {
            controller.dispatch(controller::leaveRoom);
            showCard(CARD_LOBBY);
        });

        UiTheme.ModernButton syncBtn = UiTheme.createButton("Sincronizar", UiTheme.ACCENT_INDIGO);
        syncBtn.addActionListener(e -> controller.dispatch(controller::refreshActiveRoom));

        resignBtn = UiTheme.createButton("Rendirse", UiTheme.ACCENT_ROSE);
        resignBtn.addActionListener(e -> controller.dispatch(controller::resign));

        replayBadge = UiTheme.createBadge("MODO REPLAY", UiTheme.ACCENT_INDIGO, Color.WHITE);
        replayBadge.setVisible(false);

        gameToolbar.add(backLobbyBtn);
        gameToolbar.add(syncBtn);
        gameToolbar.add(resignBtn);
        gameToolbar.add(replayBadge);

        JPanel boardContainer = new JPanel(new BorderLayout(0, 6));
        boardContainer.setOpaque(false);
        boardContainer.setMinimumSize(new Dimension(280, 300));
        boardContainer.add(gameToolbar, BorderLayout.NORTH);
        boardContainer.add(boardPanel, BorderLayout.CENTER);

        historyReplayPanel = new HistoryReplayPanel(controller);
        chatPanel = new ChatPanel(controller);

        sideSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, historyReplayPanel, chatPanel);
        sideSplit.setResizeWeight(0.65);
        sideSplit.setDividerSize(8);
        sideSplit.setBorder(null);
        sideSplit.setBackground(UiTheme.BG_CANVAS);

        mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, boardContainer, sideSplit);
        mainSplit.setResizeWeight(0.64);
        mainSplit.setDividerSize(10);
        mainSplit.setBorder(null);
        mainSplit.setBackground(UiTheme.BG_CANVAS);
        mainSplit.setContinuousLayout(true);

        gamePanel.add(mainSplit, BorderLayout.CENTER);
        gamePanel.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyResponsiveGameLayout(gamePanel.getWidth(), gamePanel.getHeight());
            }
        });

        contentCards.add(lobbyPanel, CARD_LOBBY);
        contentCards.add(gamePanel, CARD_GAME);
        add(contentCards, BorderLayout.CENTER);

        // ---- Barra de estado inferior limpia ----
        statusBarLabel = new JLabel("●  Listo.");
        statusBarLabel.setOpaque(true);
        statusBarLabel.setBackground(UiTheme.BG_HEADER);
        statusBarLabel.setForeground(UiTheme.STATUS_OK);
        statusBarLabel.setFont(UiTheme.font(Font.PLAIN, 12));
        statusBarLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER_SUBTLE),
                new EmptyBorder(7, 18, 7, 18)
        ));
        add(statusBarLabel, BorderLayout.SOUTH);

        showCard(CARD_LOBBY);
    }

    private void showCard(String card) {
        this.currentCard = card;
        cardLayout.show(contentCards, card);
        boolean isLobby = CARD_LOBBY.equals(card);
        navLobbyBtn.setButtonColors(isLobby ? UiTheme.ACCENT_BRAND : UiTheme.BG_CANVAS,
                isLobby ? Color.WHITE : UiTheme.TEXT_SECONDARY);
        navGameBtn.setButtonColors(!isLobby ? UiTheme.ACCENT_BRAND : UiTheme.BG_CANVAS,
                !isLobby ? Color.WHITE : UiTheme.TEXT_SECONDARY);
    }

    public void selectTab(int index) {
        showCard(index == 0 ? CARD_LOBBY : CARD_GAME);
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
                headerRoomLabel.setText("Sin sala activa — Crea una sala nueva o únete por código");
                headerTurnBadge.setVisible(false);
                resignBtn.setEnabled(false);
                historyReplayPanel.updateLiveRoom(null);
                chatPanel.updateMessages(List.of());
                boardPanel.updateState(controller.displayedBoard(), null, List.of(), null, false, false);
                return;
            }

            String role = room.isWhite(controller.username()) ? "Blancas"
                    : (room.isBlack(controller.username()) ? "Negras" : "Espectador");

            headerRoomLabel.setText(String.format("Sala: %s   •   Código: %s   •   %s vs %s   •   Rol: %s",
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
            Color badgeBg = switch (room.status()) {
                case "CHECK", "CHECKMATE" -> UiTheme.ACCENT_ROSE;
                case "WAITING" -> UiTheme.ACCENT_SLATE;
                default -> UiTheme.BADGE_TURN_BG;
            };
            Color badgeFg = ("CHECK".equals(room.status()) || "CHECKMATE".equals(room.status()) || "WAITING".equals(room.status()))
                    ? Color.WHITE : UiTheme.BADGE_TURN_FG;
            headerTurnBadge.setPillStyle(badgeBg, badgeFg);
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
            if (CARD_LOBBY.equals(currentCard)) {
                showCard(CARD_GAME);
            }
        });
    }

    @Override
    public void onReplayUpdated(HistoryView history, int currentStepIndex, boolean active) {
        runOnEdt(() -> {
            replayBadge.setVisible(active);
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
                showCard(CARD_GAME);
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
            statusBarLabel.setText((isError ? "▲  " : "●  ") + message);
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
