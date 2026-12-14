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
 * Ventana principal moderna con paleta unificada Marfil & Nogal.
 * Empieza en AuthPanel (sin barra de estado duplicada), mantiene el Lobby limpio
 * sin información de relojes, y reserva la barra de partida/relojes para la vista del tablero.
 */
public class ChessFrame extends JFrame implements ClientObserver {

    private static final String CARD_AUTH = "AUTH";
    private static final String CARD_LOBBY = "LOBBY";
    private static final String CARD_GAME = "GAME";

    private final ChessClientController controller;
    private final CardLayout cardLayout;
    private final JPanel contentCards;
    private final JPanel navWrap;
    private final JPanel infoRow;
    private final UiTheme.ModernButton navLobbyBtn;
    private final UiTheme.ModernButton navGameBtn;
    private final UiTheme.PillBadge userSessionBadge;
    private final UiTheme.ModernButton signOutBtn;

    private final AuthPanel authPanel;
    private final LobbyPanel lobbyPanel;
    private final BoardPanel boardPanel;
    private final HistoryReplayPanel historyReplayPanel;
    private final ChatPanel chatPanel;

    private final JSplitPane mainSplit;
    private final JSplitPane sideSplit;

    private final JLabel headerRoomLabel;
    private final UiTheme.PillBadge headerTurnBadge;
    private final UiTheme.PillBadge whiteClockBadge;
    private final UiTheme.PillBadge blackClockBadge;
    private final UiTheme.PillBadge replayBadge;
    private final JLabel statusBarLabel;
    private final UiTheme.ModernButton resignBtn;
    private final UiTheme.ModernButton offerDrawBtn;
    private final UiTheme.ModernButton acceptDrawBtn;
    private final UiTheme.ModernButton declineDrawBtn;

    private final Timer clockUiTimer;
    private long lastRoomSyncEpochMs = System.currentTimeMillis();

    private String currentCard = CARD_AUTH;
    private boolean verticalLayout = false;

    public ChessFrame(ChessClientController controller, String serverUrl) {
        super("Chess Software — Sistema de Salas de Ajedrez");
        this.controller = controller;
        this.controller.addObserver(this);
        this.controller.setPromotionChooser(this::promptPromotionChoice);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                clockUiTimer.stop();
                controller.shutdown();
            }
        });

        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int initialW = Math.max(780, Math.min(1180, (int) (screen.width * 0.78)));
        int initialH = Math.max(620, Math.min(770, (int) (screen.height * 0.82)));
        setSize(initialW, initialH);
        setMinimumSize(new Dimension(560, 520));
        setLocationRelativeTo(null);
        getContentPane().setBackground(UiTheme.BG_CANVAS);
        setLayout(new BorderLayout());

        // ---- Cabecera moderna limpia ----
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setBackground(UiTheme.BG_HEADER);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER_SUBTLE),
                new EmptyBorder(10, 18, 10, 18)
        ));

        // Fila 1: Marca + Navegación tipo píldora + Cuenta/Servidor
        JPanel topRow = new JPanel(new BorderLayout(12, 0));
        topRow.setOpaque(false);

        JLabel brand = new JLabel("Chess Software", UiTheme.createCrownIcon(UiTheme.ACCENT_BRAND, 20), SwingConstants.LEFT);
        brand.setIconTextGap(9);
        brand.setForeground(UiTheme.ACCENT_BRAND);
        brand.setFont(UiTheme.font(Font.BOLD, 16));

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

        navWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        navWrap.setOpaque(false);
        navWrap.add(navSwitch);

        JPanel rightTop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightTop.setOpaque(false);

        userSessionBadge = UiTheme.createBadge(" ", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        userSessionBadge.setVisible(false);

        signOutBtn = UiTheme.createSoftButton("Cerrar sesión", UiTheme.BG_SUBCARD, UiTheme.TEXT_SECONDARY);
        signOutBtn.setBorder(new EmptyBorder(5, 11, 5, 11));
        signOutBtn.setFont(UiTheme.font(Font.BOLD, 11));
        signOutBtn.setVisible(false);
        signOutBtn.addActionListener(e -> handleSignOut());

        JLabel serverLabel = new JLabel(serverUrl.replace("http://", ""));
        serverLabel.setForeground(UiTheme.TEXT_MUTED);
        serverLabel.setFont(UiTheme.font(Font.PLAIN, 12));

        rightTop.add(userSessionBadge);
        rightTop.add(signOutBtn);
        rightTop.add(serverLabel);

        topRow.add(brand, BorderLayout.WEST);
        topRow.add(navWrap, BorderLayout.CENTER);
        topRow.add(rightTop, BorderLayout.EAST);

        // Fila 2: Contexto de partida + Relojes + Turno (visible SOLO en Tablero y Partida)
        infoRow = new JPanel(new BorderLayout(10, 0));
        infoRow.setOpaque(false);
        infoRow.setBorder(new EmptyBorder(4, 0, 0, 0));

        headerRoomLabel = new JLabel("Sin sala activa — Crea una sala o únete desde el Lobby");
        headerRoomLabel.setForeground(UiTheme.TEXT_SECONDARY);
        headerRoomLabel.setFont(UiTheme.font(Font.PLAIN, 12));

        JPanel rightBadges = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        rightBadges.setOpaque(false);

        whiteClockBadge = UiTheme.createBadge("Blancas 10:00", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        whiteClockBadge.setVisible(false);
        blackClockBadge = UiTheme.createBadge("Negras 10:00", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        blackClockBadge.setVisible(false);

        headerTurnBadge = UiTheme.createBadge(" ", UiTheme.BADGE_TURN_BG, UiTheme.BADGE_TURN_FG);
        headerTurnBadge.setVisible(false);

        rightBadges.add(whiteClockBadge);
        rightBadges.add(blackClockBadge);
        rightBadges.add(headerTurnBadge);

        infoRow.add(headerRoomLabel, BorderLayout.CENTER);
        infoRow.add(rightBadges, BorderLayout.EAST);

        header.add(topRow, BorderLayout.NORTH);
        header.add(infoRow, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        // ---- Vistas principales mediante CardLayout ----
        cardLayout = new CardLayout();
        contentCards = new JPanel(cardLayout);
        contentCards.setBackground(UiTheme.BG_CANVAS);

        authPanel = new AuthPanel(controller, () -> {
            updateUserBadge(controller.username(), controller.isAuthenticated());
            showCard(CARD_LOBBY);
            controller.refreshRooms();
        });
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

        UiTheme.ModernButton syncBtn = UiTheme.createSoftButton("Sincronizar", UiTheme.BG_CARD, UiTheme.TEXT_PRIMARY);
        syncBtn.addActionListener(e -> controller.dispatch(controller::refreshActiveRoom));

        offerDrawBtn = UiTheme.createSoftButton("Ofrecer tablas", UiTheme.BG_CARD, UiTheme.TEXT_PRIMARY);
        offerDrawBtn.setEnabled(false);
        offerDrawBtn.addActionListener(e -> controller.dispatch(controller::offerDraw));

        acceptDrawBtn = UiTheme.createButton("Aceptar tablas", UiTheme.ACCENT_EMERALD);
        acceptDrawBtn.setVisible(false);
        acceptDrawBtn.addActionListener(e -> controller.dispatch(() -> controller.respondDraw(true)));

        declineDrawBtn = UiTheme.createSoftButton("Rechazar", UiTheme.BG_SUBCARD, UiTheme.TEXT_SECONDARY);
        declineDrawBtn.setVisible(false);
        declineDrawBtn.addActionListener(e -> controller.dispatch(() -> controller.respondDraw(false)));

        resignBtn = UiTheme.createSoftButton("Rendirse", new Color(252, 236, 238), UiTheme.ACCENT_ROSE);
        resignBtn.addActionListener(e -> controller.dispatch(controller::resign));

        replayBadge = UiTheme.createBadge("MODO REPLAY", UiTheme.ACCENT_BRAND, Color.WHITE);
        replayBadge.setVisible(false);

        gameToolbar.add(backLobbyBtn);
        gameToolbar.add(syncBtn);
        gameToolbar.add(offerDrawBtn);
        gameToolbar.add(acceptDrawBtn);
        gameToolbar.add(declineDrawBtn);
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

        contentCards.add(authPanel, CARD_AUTH);
        contentCards.add(lobbyPanel, CARD_LOBBY);
        contentCards.add(gamePanel, CARD_GAME);
        add(contentCards, BorderLayout.CENTER);

        // ---- Barra de estado inferior (oculta en AuthPanel para evitar duplicidad) ----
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

        clockUiTimer = new Timer(250, e -> refreshClockBadges());
        clockUiTimer.start();

        showCard(CARD_AUTH);
    }

    private void handleSignOut() {
        if (controller.activeRoom() != null) {
            controller.leaveRoom();
        }
        String previousUser = controller.username();
        controller.logout();
        authPanel.resetForLogin(previousUser);
        showCard(CARD_AUTH);
    }

    private void updateUserBadge(String username, boolean authenticated) {
        if (authenticated) {
            userSessionBadge.setText("● " + username);
            userSessionBadge.setPillStyle(UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
            signOutBtn.setText("Cerrar sesión");
        } else {
            userSessionBadge.setText("○ " + username + " (Invitado)");
            userSessionBadge.setPillStyle(UiTheme.BG_SUBCARD, UiTheme.TEXT_SECONDARY);
            signOutBtn.setText("Cambiar cuenta");
        }
        setTitle("Chess Software — " + username
                + (controller.activeRoom() != null
                ? " | Sala " + controller.activeRoom().code() + " (" + controller.activeRoom().name() + ")"
                : ""));
    }

    private String promptPromotionChoice(software.ulpgc.chess.core.model.board.Color color) {
        String[] labels = color == software.ulpgc.chess.core.model.board.Color.White
                ? new String[]{"♕ Dama", "♖ Torre", "♗ Alfil", "♘ Caballo"}
                : new String[]{"♛ Dama", "♜ Torre", "♝ Alfil", "♞ Caballo"};
        String[] codes = {"Q", "R", "B", "N"};
        int choice = JOptionPane.showOptionDialog(
                this,
                "Elige la pieza para coronar tu peón:",
                "Coronación de peón",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                labels,
                labels[0]
        );
        if (choice < 0 || choice >= codes.length) {
            return null;
        }
        return codes[choice];
    }

    private void showCard(String card) {
        this.currentCard = card;
        cardLayout.show(contentCards, card);
        boolean isAuth = CARD_AUTH.equals(card);
        boolean isLobby = CARD_LOBBY.equals(card);
        boolean isGame = CARD_GAME.equals(card);

        navWrap.setVisible(!isAuth);
        infoRow.setVisible(isGame);
        userSessionBadge.setVisible(!isAuth);
        signOutBtn.setVisible(!isAuth);
        statusBarLabel.setVisible(!isAuth);

        if (!isAuth) {
            updateUserBadge(controller.username(), controller.isAuthenticated());
            navLobbyBtn.setButtonColors(isLobby ? UiTheme.ACCENT_BRAND : UiTheme.BG_CANVAS,
                    isLobby ? Color.WHITE : UiTheme.TEXT_SECONDARY);
            navGameBtn.setButtonColors(isGame ? UiTheme.ACCENT_BRAND : UiTheme.BG_CANVAS,
                    isGame ? Color.WHITE : UiTheme.TEXT_SECONDARY);
            boolean hasLiveGame = controller.activeRoom() != null && controller.activeRoom().isActiveGame();
            navGameBtn.setText(hasLiveGame && isLobby ? "● Tablero y Partida" : "Tablero y Partida");
        } else {
            setTitle("Chess Software — Acceso");
        }
    }

    public void selectTab(int index) {
        if (index < 0) {
            showCard(CARD_AUTH);
        } else {
            showCard(index == 0 ? CARD_LOBBY : CARD_GAME);
        }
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
    public void onAuthChanged(String username, boolean authenticated) {
        runOnEdt(() -> updateUserBadge(username, authenticated));
    }

    @Override
    public void onRoomsUpdated(List<RoomView> rooms) {
        runOnEdt(() -> lobbyPanel.updateRooms(rooms));
    }

    @Override
    public void onActiveRoomUpdated(RoomView room) {
        this.lastRoomSyncEpochMs = System.currentTimeMillis();
        runOnEdt(() -> {
            updateUserBadge(controller.username(), controller.isAuthenticated());
            if (room == null) {
                headerRoomLabel.setText("Sin sala activa — Crea una sala o únete desde el Lobby");
                headerTurnBadge.setVisible(false);
                whiteClockBadge.setVisible(false);
                blackClockBadge.setVisible(false);
                resignBtn.setEnabled(false);
                offerDrawBtn.setEnabled(false);
                acceptDrawBtn.setVisible(false);
                declineDrawBtn.setVisible(false);
                navGameBtn.setText("Tablero y Partida");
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
                case "DRAW" -> room.resultReason() != null ? room.resultReason() : "TABLAS";
                case "RESIGNED" -> "RENDICIÓN • Gana " + room.winner();
                case "TIMEOUT" -> "TIEMPO AGOTADO • Gana " + room.winner();
                case "ABANDONED" -> "ABANDONO • Gana " + room.winner();
                default -> "Turno: " + translateTurn(room.turn());
            };
            headerTurnBadge.setText(statusText);
            Color badgeBg = switch (room.status()) {
                case "CHECK", "CHECKMATE", "TIMEOUT", "ABANDONED" -> UiTheme.ACCENT_ROSE;
                case "WAITING", "STALEMATE", "DRAW" -> UiTheme.ACCENT_SLATE;
                default -> UiTheme.BADGE_TURN_BG;
            };
            Color badgeFg = ("CHECK".equals(room.status())
                    || "CHECKMATE".equals(room.status())
                    || "TIMEOUT".equals(room.status())
                    || "ABANDONED".equals(room.status())
                    || "WAITING".equals(room.status())
                    || "STALEMATE".equals(room.status())
                    || "DRAW".equals(room.status()))
                    ? Color.WHITE : UiTheme.BADGE_TURN_FG;
            headerTurnBadge.setPillStyle(badgeBg, badgeFg);
            headerTurnBadge.setVisible(true);

            boolean isActivePlayer = !room.isSpectator(controller.username()) && room.isActiveGame();
            resignBtn.setEnabled(isActivePlayer);

            boolean pendingForMe = isActivePlayer && room.hasPendingDrawOfferFor(controller.username());
            boolean offeredByMe = isActivePlayer && room.hasDrawOfferedBy(controller.username());
            acceptDrawBtn.setVisible(pendingForMe);
            declineDrawBtn.setVisible(pendingForMe);
            offerDrawBtn.setVisible(!pendingForMe);
            offerDrawBtn.setEnabled(isActivePlayer && !offeredByMe);
            offerDrawBtn.setText(offeredByMe ? "Tablas ofrecidas..." : "Ofrecer tablas");

            refreshClockBadges();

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

    private void refreshClockBadges() {
        RoomView room = controller.activeRoom();
        if (room == null || !room.hasClock()) {
            whiteClockBadge.setVisible(false);
            blackClockBadge.setVisible(false);
            return;
        }
        long elapsed = room.isActiveGame() ? Math.max(0L, System.currentTimeMillis() - lastRoomSyncEpochMs) : 0L;
        boolean whiteRunning = room.isActiveGame() && "White".equalsIgnoreCase(room.turn());
        boolean blackRunning = room.isActiveGame() && "Black".equalsIgnoreCase(room.turn());

        long wMs = Math.max(0L, room.whiteTimeMillis() - (whiteRunning ? elapsed : 0L));
        long bMs = Math.max(0L, room.blackTimeMillis() - (blackRunning ? elapsed : 0L));

        whiteClockBadge.setText("Blancas " + formatClock(wMs));
        blackClockBadge.setText("Negras " + formatClock(bMs));

        whiteClockBadge.setPillStyle(
                wMs <= 30_000 && whiteRunning ? UiTheme.ACCENT_ROSE : (whiteRunning ? UiTheme.ACCENT_BRAND : UiTheme.BG_SUBCARD),
                whiteRunning ? Color.WHITE : UiTheme.TEXT_PRIMARY
        );
        blackClockBadge.setPillStyle(
                bMs <= 30_000 && blackRunning ? UiTheme.ACCENT_ROSE : (blackRunning ? UiTheme.ACCENT_BRAND : UiTheme.BG_SUBCARD),
                blackRunning ? Color.WHITE : UiTheme.TEXT_PRIMARY
        );
        whiteClockBadge.setVisible(true);
        blackClockBadge.setVisible(true);
    }

    private static String formatClock(long millis) {
        long totalSec = Math.max(0L, (millis + 999L) / 1000L);
        long mins = totalSec / 60L;
        long secs = totalSec % 60L;
        return String.format("%02d:%02d", mins, secs);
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
            if (CARD_AUTH.equals(currentCard)) {
                if (isError) {
                    authPanel.showInlineError(message);
                }
                return;
            }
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
