package software.ulpgc.chess.frontend.infrastructure.adapters.ui;

import software.ulpgc.chess.frontend.architecture.model.FrontendModels.HistoryView;
import software.ulpgc.chess.frontend.architecture.model.FrontendModels.MaterialView;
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
 * Ventana principal con disposición estilo Chess.com y paleta Marfil & Nogal:
 * - Pantalla inicial de acceso limpia (AuthPanel).
 * - Menú lateral izquierdo fijo (Jugar, Partida, Histórico + perfil y Cerrar sesión).
 * - Vista de Partida con barras de jugador, capturas y relojes pegadas arriba/abajo del tablero,
 *   y panel derecho con jugadas en 2 columnas, Replay integrado, acciones y chat.
 */
public class ChessFrame extends JFrame implements ClientObserver {

    private static final String CARD_AUTH = "AUTH";
    private static final String CARD_LOBBY = "LOBBY";
    private static final String CARD_GAME = "GAME";
    private static final String CARD_HISTORY = "HISTORY";

    private final ChessClientController controller;
    private final String displayServer;
    private final CardLayout cardLayout;
    private final JPanel contentCards;

    // Sidebar izquierdo (oculto en AuthPanel)
    private final JPanel sidebar;
    private final UiTheme.ModernButton navLobbyBtn;
    private final UiTheme.ModernButton navGameBtn;
    private final UiTheme.ModernButton navHistoryBtn;
    private final JLabel sidebarUserLabel;
    private final JLabel sidebarRoleLabel;
    private final UiTheme.ModernButton signOutBtn;

    // Barra superior ligera (visible solo en AuthPanel)
    private final JPanel authTopBar;

    // Vistas
    private final AuthPanel authPanel;
    private final LobbyPanel lobbyPanel;
    private final HistoryListPanel historyListPanel;
    private final BoardPanel boardPanel;
    private final HistoryReplayPanel historyReplayPanel;
    private final ChatPanel chatPanel;

    // Barras de jugador pegadas arriba (rival) y abajo (tú) del tablero
    private final PlayerBar topPlayerBar;
    private final PlayerBar bottomPlayerBar;

    private final JSplitPane mainSplit;
    private final JSplitPane sideSplit;
    private final JPanel alertBannerWrap;
    private final JLabel alertLabel;
    private final Timer alertTimer;
    private final JLabel statusBarLabel;

    private final Timer clockUiTimer;
    private long lastRoomSyncEpochMs = System.currentTimeMillis();

    private String currentCard = CARD_AUTH;
    private boolean verticalLayout = false;
    private String lastActiveRoomId = null;
    private String announcedFinishedKey = null;

    public ChessFrame(ChessClientController controller, String serverUrl) {
        super("Chess Software — Sistema de Salas de Ajedrez");
        this.controller = controller;
        this.displayServer = serverUrl.replace("http://", "");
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
        int initialW = Math.max(880, Math.min(1220, (int) (screen.width * 0.80)));
        int initialH = Math.max(640, Math.min(790, (int) (screen.height * 0.84)));
        setSize(initialW, initialH);
        setMinimumSize(new Dimension(680, 560));
        setLocationRelativeTo(null);
        getContentPane().setBackground(UiTheme.BG_CANVAS);
        setLayout(new BorderLayout());

        // ---- Cabecera minimalista solo para pantalla de Acceso ----
        authTopBar = new JPanel(new BorderLayout());
        authTopBar.setBackground(UiTheme.BG_HEADER);
        authTopBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER_SUBTLE),
                new EmptyBorder(10, 18, 10, 18)
        ));
        JLabel authBrand = new JLabel("Chess Software", UiTheme.createCrownIcon(UiTheme.ACCENT_BRAND, 20), SwingConstants.LEFT);
        authBrand.setIconTextGap(9);
        authBrand.setForeground(UiTheme.ACCENT_BRAND);
        authBrand.setFont(UiTheme.font(Font.BOLD, 16));
        JLabel authServer = new JLabel(displayServer);
        authServer.setForeground(UiTheme.TEXT_MUTED);
        authServer.setFont(UiTheme.font(Font.PLAIN, 12));
        authTopBar.add(authBrand, BorderLayout.WEST);
        authTopBar.add(authServer, BorderLayout.EAST);
        add(authTopBar, BorderLayout.NORTH);

        // ---- Menú lateral izquierdo fijo (estilo Chess.com en Marfil & Nogal) ----
        sidebar = new JPanel(new BorderLayout(0, 16));
        sidebar.setPreferredSize(new Dimension(186, 0));
        sidebar.setBackground(UiTheme.BG_HEADER);
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, UiTheme.BORDER_SUBTLE),
                new EmptyBorder(18, 14, 16, 14)
        ));

        JPanel sidebarTop = new JPanel();
        sidebarTop.setLayout(new BoxLayout(sidebarTop, BoxLayout.Y_AXIS));
        sidebarTop.setOpaque(false);

        JLabel sideBrand = new JLabel("Chess Software", UiTheme.createCrownIcon(UiTheme.ACCENT_BRAND, 18), SwingConstants.LEFT);
        sideBrand.setIconTextGap(8);
        sideBrand.setForeground(UiTheme.ACCENT_BRAND);
        sideBrand.setFont(UiTheme.font(Font.BOLD, 14));
        sideBrand.setAlignmentX(Component.LEFT_ALIGNMENT);
        sideBrand.setBorder(new EmptyBorder(0, 4, 16, 0));

        navLobbyBtn = createSidebarNavButton("Jugar");
        navGameBtn = createSidebarNavButton("Partida");
        navHistoryBtn = createSidebarNavButton("Histórico");

        navLobbyBtn.addActionListener(e -> {
            controller.dispatch(controller::refreshRooms);
            showCard(CARD_LOBBY);
        });
        navGameBtn.addActionListener(e -> showCard(CARD_GAME));
        navHistoryBtn.addActionListener(e -> {
            controller.dispatch(controller::refreshRooms);
            showCard(CARD_HISTORY);
        });

        sidebarTop.add(sideBrand);
        sidebarTop.add(navLobbyBtn);
        sidebarTop.add(Box.createVerticalStrut(6));
        sidebarTop.add(navGameBtn);
        sidebarTop.add(Box.createVerticalStrut(6));
        sidebarTop.add(navHistoryBtn);

        // Bloque inferior del sidebar: perfil + servidor + cerrar sesión
        JPanel sidebarBottom = new JPanel();
        sidebarBottom.setLayout(new BoxLayout(sidebarBottom, BoxLayout.Y_AXIS));
        sidebarBottom.setOpaque(false);

        UiTheme.RoundedPanel profileBox = new UiTheme.RoundedPanel(12, UiTheme.BG_SUBCARD, UiTheme.BORDER_SUBTLE, false);
        profileBox.setLayout(new BoxLayout(profileBox, BoxLayout.Y_AXIS));
        profileBox.setBorder(new EmptyBorder(10, 12, 10, 10));
        profileBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        profileBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));

        sidebarUserLabel = new JLabel("● Usuario");
        sidebarUserLabel.setFont(UiTheme.font(Font.BOLD, 13));
        sidebarUserLabel.setForeground(UiTheme.TEXT_PRIMARY);
        sidebarUserLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        sidebarRoleLabel = new JLabel("Invitado");
        sidebarRoleLabel.setFont(UiTheme.font(Font.PLAIN, 11));
        sidebarRoleLabel.setForeground(UiTheme.TEXT_SECONDARY);
        sidebarRoleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sidebarServerLabel = new JLabel(displayServer + " ");
        sidebarServerLabel.setFont(UiTheme.font(Font.PLAIN, 11));
        sidebarServerLabel.setForeground(UiTheme.TEXT_MUTED);
        sidebarServerLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebarServerLabel.setBorder(new EmptyBorder(0, 0, 0, 6));

        profileBox.add(sidebarUserLabel);
        profileBox.add(Box.createVerticalStrut(2));
        profileBox.add(sidebarRoleLabel);
        profileBox.add(Box.createVerticalStrut(1));
        profileBox.add(sidebarServerLabel);

        signOutBtn = UiTheme.createSoftButton("Cerrar sesión", UiTheme.BG_SUBCARD, UiTheme.TEXT_SECONDARY);
        signOutBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        signOutBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        signOutBtn.setFont(UiTheme.font(Font.BOLD, 12));
        signOutBtn.addActionListener(e -> handleSignOut());

        sidebarBottom.add(profileBox);
        sidebarBottom.add(Box.createVerticalStrut(8));
        sidebarBottom.add(signOutBtn);

        sidebar.add(sidebarTop, BorderLayout.NORTH);
        sidebar.add(sidebarBottom, BorderLayout.SOUTH);
        add(sidebar, BorderLayout.WEST);

        // ---- Vistas principales mediante CardLayout ----
        cardLayout = new CardLayout();
        contentCards = new JPanel(cardLayout);
        contentCards.setBackground(UiTheme.BG_CANVAS);

        authPanel = new AuthPanel(controller, () -> {
            updateUserSidebar(controller.username(), controller.isAuthenticated());
            showCard(CARD_LOBBY);
            controller.refreshRooms();
        });
        lobbyPanel = new LobbyPanel(controller);
        historyListPanel = new HistoryListPanel(controller);

        // ---- Vista de Partida (Tablero + Barras de jugador arriba/abajo + Panel derecho) ----
        JPanel gamePanel = new JPanel(new BorderLayout());
        gamePanel.setBackground(UiTheme.BG_CANVAS);
        gamePanel.setBorder(new EmptyBorder(14, 18, 14, 18));

        topPlayerBar = new PlayerBar();
        boardPanel = new BoardPanel(sq -> controller.dispatch(() -> controller.selectSquare(sq)));
        bottomPlayerBar = new PlayerBar();

        JPanel boardColumn = new JPanel(new BorderLayout(0, 8));
        boardColumn.setOpaque(false);
        boardColumn.setMinimumSize(new Dimension(320, 360));
        boardColumn.add(topPlayerBar, BorderLayout.NORTH);
        boardColumn.add(boardPanel, BorderLayout.CENTER);
        boardColumn.add(bottomPlayerBar, BorderLayout.SOUTH);

        historyReplayPanel = new HistoryReplayPanel(controller);
        chatPanel = new ChatPanel(controller);

        sideSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, historyReplayPanel, chatPanel);
        sideSplit.setResizeWeight(0.66);
        sideSplit.setDividerSize(8);
        sideSplit.setBorder(null);
        sideSplit.setBackground(UiTheme.BG_CANVAS);

        mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, boardColumn, sideSplit);
        mainSplit.setResizeWeight(0.65);
        mainSplit.setDividerSize(12);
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
        contentCards.add(historyListPanel, CARD_HISTORY);

        // ---- Banner unificado de avisos y errores (sin popups JOptionPane ni duplicados) ----
        alertBannerWrap = new JPanel(new BorderLayout());
        alertBannerWrap.setBackground(UiTheme.BG_CANVAS);
        alertBannerWrap.setBorder(new EmptyBorder(12, 18, 0, 18));

        UiTheme.RoundedPanel alertBanner = new UiTheme.RoundedPanel(10, new Color(253, 240, 241), new Color(235, 195, 200), false);
        alertBanner.setLayout(new BorderLayout(10, 0));
        alertBanner.setBorder(new EmptyBorder(8, 14, 8, 10));

        alertLabel = new JLabel("");
        alertLabel.setFont(UiTheme.font(Font.BOLD, 12));
        alertLabel.setForeground(UiTheme.STATUS_ERR);

        JButton dismissAlertBtn = new JButton("×");
        dismissAlertBtn.setBorderPainted(false);
        dismissAlertBtn.setContentAreaFilled(false);
        dismissAlertBtn.setFocusPainted(false);
        dismissAlertBtn.setFocusable(false);
        dismissAlertBtn.setFont(UiTheme.font(Font.BOLD, 15));
        dismissAlertBtn.setForeground(UiTheme.STATUS_ERR);
        dismissAlertBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        dismissAlertBtn.setBorder(new EmptyBorder(0, 6, 0, 4));
        dismissAlertBtn.addActionListener(e -> hideAlertBanner());

        alertBanner.add(alertLabel, BorderLayout.CENTER);
        alertBanner.add(dismissAlertBtn, BorderLayout.EAST);
        alertBannerWrap.add(alertBanner, BorderLayout.CENTER);
        alertBannerWrap.setVisible(false);

        alertTimer = new Timer(6000, e -> hideAlertBanner());
        alertTimer.setRepeats(false);

        JPanel centerStage = new JPanel(new BorderLayout());
        centerStage.setBackground(UiTheme.BG_CANVAS);
        centerStage.add(alertBannerWrap, BorderLayout.NORTH);
        centerStage.add(contentCards, BorderLayout.CENTER);
        add(centerStage, BorderLayout.CENTER);

        // ---- Barra de estado inferior (oculta en AuthPanel) ----
        statusBarLabel = new JLabel("●  Listo.");
        statusBarLabel.setOpaque(true);
        statusBarLabel.setBackground(UiTheme.BG_HEADER);
        statusBarLabel.setForeground(UiTheme.STATUS_OK);
        statusBarLabel.setFont(UiTheme.font(Font.PLAIN, 12));
        statusBarLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER_SUBTLE),
                new EmptyBorder(6, 18, 6, 18)
        ));
        add(statusBarLabel, BorderLayout.SOUTH);

        clockUiTimer = new Timer(250, e -> refreshPlayerBars());
        clockUiTimer.start();

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int targetSidebarW = getWidth() < 1040 ? 182 : 190;
                if (sidebar.getPreferredSize().width != targetSidebarW) {
                    sidebar.setPreferredSize(new Dimension(targetSidebarW, 0));
                    revalidate();
                }
            }
        });

        showCard(CARD_AUTH);
    }

    private UiTheme.ModernButton createSidebarNavButton(String label) {
        UiTheme.ModernButton btn = UiTheme.createSoftButton(label, UiTheme.BG_HEADER, UiTheme.TEXT_SECONDARY);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setBorder(new EmptyBorder(10, 14, 10, 14));
        btn.setFont(UiTheme.font(Font.BOLD, 13));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        return btn;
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

    private void updateUserSidebar(String username, boolean authenticated) {
        if (authenticated) {
            sidebarUserLabel.setText("● " + username);
            sidebarRoleLabel.setText("Cuenta verificada");
            signOutBtn.setText("Cerrar sesión");
        } else {
            sidebarUserLabel.setText("○ " + username);
            sidebarRoleLabel.setText("Modo invitado");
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
        boolean isHistory = CARD_HISTORY.equals(card);

        authTopBar.setVisible(isAuth);
        sidebar.setVisible(!isAuth);
        statusBarLabel.setVisible(!isAuth);
        hideAlertBanner();

        if (!isAuth) {
            updateUserSidebar(controller.username(), controller.isAuthenticated());
            styleNav(navLobbyBtn, isLobby);
            styleNav(navGameBtn, isGame);
            styleNav(navHistoryBtn, isHistory);
            boolean hasLiveGame = controller.activeRoom() != null && controller.activeRoom().isActiveGame();
            navGameBtn.setText(hasLiveGame && !isGame ? "● Partida" : "Partida");
        } else {
            setTitle("Chess Software — Acceso");
        }
    }

    private void styleNav(UiTheme.ModernButton btn, boolean active) {
        btn.setButtonColors(
                active ? UiTheme.ACCENT_BRAND : UiTheme.BG_HEADER,
                active ? Color.WHITE : UiTheme.TEXT_SECONDARY
        );
    }

    public void selectTab(int index) {
        if (index < 0) {
            showCard(CARD_AUTH);
        } else if (index == 0) {
            showCard(CARD_LOBBY);
        } else if (index == 1) {
            showCard(CARD_GAME);
        } else {
            showCard(CARD_HISTORY);
        }
    }

    private void applyResponsiveGameLayout(int width, int height) {
        if (width <= 0 || height <= 0) return;
        boolean shouldBeVertical = width < 680;
        if (shouldBeVertical != verticalLayout) {
            verticalLayout = shouldBeVertical;
            if (verticalLayout) {
                mainSplit.setOrientation(JSplitPane.VERTICAL_SPLIT);
                mainSplit.setResizeWeight(0.62);
                sideSplit.setOrientation(JSplitPane.HORIZONTAL_SPLIT);
                sideSplit.setResizeWeight(0.55);
                SwingUtilities.invokeLater(() -> {
                    mainSplit.setDividerLocation((int) (height * 0.62));
                    sideSplit.setDividerLocation((int) (width * 0.55));
                });
            } else {
                mainSplit.setOrientation(JSplitPane.HORIZONTAL_SPLIT);
                mainSplit.setResizeWeight(0.65);
                sideSplit.setOrientation(JSplitPane.VERTICAL_SPLIT);
                sideSplit.setResizeWeight(0.66);
                SwingUtilities.invokeLater(() -> {
                    mainSplit.setDividerLocation((int) (width * 0.65));
                    sideSplit.setDividerLocation((int) (height * 0.64));
                });
            }
            revalidate();
            repaint();
        }
    }

    @Override
    public void onAuthChanged(String username, boolean authenticated) {
        runOnEdt(() -> updateUserSidebar(username, authenticated));
    }

    @Override
    public void onRoomsUpdated(List<RoomView> rooms) {
        runOnEdt(() -> {
            lobbyPanel.updateRooms(rooms);
            historyListPanel.updateRooms(rooms);
        });
    }

    @Override
    public void onActiveRoomUpdated(RoomView room) {
        this.lastRoomSyncEpochMs = System.currentTimeMillis();
        runOnEdt(() -> {
            updateUserSidebar(controller.username(), controller.isAuthenticated());
            refreshPlayerBars();

            boolean flipped = room != null && room.isBlack(controller.username());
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
            chatPanel.updateMessages(room != null ? room.chat() : List.of());

            if (room != null && (CARD_LOBBY.equals(currentCard) || CARD_HISTORY.equals(currentCard))) {
                showCard(CARD_GAME);
            } else if (room == null) {
                navGameBtn.setText("Partida");
                lastActiveRoomId = null;
            }

            if (room != null) {
                if (room.isActiveGame()) {
                    lastActiveRoomId = room.id();
                } else if (!"WAITING".equals(room.status())) {
                    String finishMsg = buildFinishStatusMessage(room);
                    statusBarLabel.setText("●  " + finishMsg);
                    statusBarLabel.setForeground(UiTheme.ACCENT_BRAND);

                    String finishKey = room.id() + ":" + room.status();
                    boolean justFinishedLive = room.id().equals(lastActiveRoomId);
                    if (justFinishedLive && !finishKey.equals(announcedFinishedKey) && isVisible() && getX() > -1000) {
                        announcedFinishedKey = finishKey;
                        SwingUtilities.invokeLater(() -> showGameOverDialog(room));
                    }
                }
            }
        });
    }

    private String buildFinishStatusMessage(RoomView room) {
        String reason = HistoryReplayPanel.describeFinishReason(room);
        if (room.winner() != null && !room.winner().isBlank()) {
            return "Partida finalizada — Ganador: " + room.winner() + " (" + reason + ")";
        }
        return "Partida finalizada en tablas (" + reason + ")";
    }

    private void showGameOverDialog(RoomView room) {
        JDialog dialog = new JDialog(this, "Fin de la partida", true);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BG_CANVAS);
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        UiTheme.RoundedPanel card = new UiTheme.RoundedPanel(16, UiTheme.BG_CARD, UiTheme.BORDER_SUBTLE, true);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(22, 26, 20, 26));

        boolean hasWinner = room.winner() != null && !room.winner().isBlank();
        boolean iWon = hasWinner && room.winner().equalsIgnoreCase(controller.username());
        boolean iPlayed = room.isWhite(controller.username()) || room.isBlack(controller.username());

        JLabel iconLbl = new JLabel(UiTheme.createCrownIcon(UiTheme.ACCENT_BRAND, 36));
        iconLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        String headline = !hasWinner
                ? ("STALEMATE".equals(room.status()) ? "Empate por ahogado" : "Tablas")
                : (iWon ? "¡Has ganado!" : (iPlayed ? "Victoria de " + room.winner() : "Ganó " + room.winner()));
        JLabel titleLbl = new JLabel(headline);
        titleLbl.setFont(UiTheme.font(Font.BOLD, 20));
        titleLbl.setForeground(UiTheme.ACCENT_BRAND);
        titleLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        String reason = HistoryReplayPanel.describeFinishReason(room);
        String detailText = hasWinner
                ? "Ganador: " + room.winner() + "  ·  " + reason
                : reason;
        JLabel detailLbl = new JLabel(detailText);
        detailLbl.setFont(UiTheme.font(Font.PLAIN, 13));
        detailLbl.setForeground(UiTheme.TEXT_SECONDARY);
        detailLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.CENTER_ALIGNMENT);

        UiTheme.ModernButton replayBtn = UiTheme.createButton("Ver Replay", UiTheme.ACCENT_BRAND);
        replayBtn.addActionListener(e -> {
            dialog.dispose();
            controller.dispatch(() -> controller.openHistoryReplay(room.id()));
        });

        UiTheme.ModernButton lobbyBtn = UiTheme.createSoftButton("Volver al Lobby", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        lobbyBtn.addActionListener(e -> {
            dialog.dispose();
            controller.dispatch(controller::refreshRooms);
            showCard(CARD_LOBBY);
        });

        UiTheme.ModernButton closeBtn = UiTheme.createSoftButton("Ver tablero", UiTheme.BG_SUBCARD, UiTheme.TEXT_SECONDARY);
        closeBtn.addActionListener(e -> dialog.dispose());

        btnRow.add(replayBtn);
        btnRow.add(lobbyBtn);
        btnRow.add(closeBtn);

        card.add(iconLbl);
        card.add(Box.createVerticalStrut(10));
        card.add(titleLbl);
        card.add(Box.createVerticalStrut(6));
        card.add(detailLbl);
        card.add(Box.createVerticalStrut(18));
        card.add(btnRow);

        root.add(card, BorderLayout.CENTER);
        dialog.setContentPane(root);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void refreshPlayerBars() {
        RoomView room = controller.activeRoom();
        if (room == null) {
            topPlayerBar.setEmpty("Rival");
            bottomPlayerBar.setEmpty(controller.username());
            return;
        }
        boolean flipped = room.isBlack(controller.username());
        MaterialView mat = controller.displayedMaterial();

        long elapsed = room.isActiveGame() ? Math.max(0L, System.currentTimeMillis() - lastRoomSyncEpochMs) : 0L;
        boolean whiteTurn = room.isActiveGame() && "White".equalsIgnoreCase(room.turn());
        boolean blackTurn = room.isActiveGame() && "Black".equalsIgnoreCase(room.turn());

        long wMs = room.hasClock() ? Math.max(0L, room.whiteTimeMillis() - (whiteTurn ? elapsed : 0L)) : -1L;
        long bMs = room.hasClock() ? Math.max(0L, room.blackTimeMillis() - (blackTurn ? elapsed : 0L)) : -1L;

        String whiteName = room.whitePlayer() + (room.isWhite(controller.username()) ? " (Tú)" : "");
        String blackName = room.blackPlayer() != null
                ? room.blackPlayer() + (room.isBlack(controller.username()) ? " (Tú)" : "")
                : "Esperando rival...";

        String capWhite = formatCaptured(mat != null ? mat.capturedByWhite() : null);
        String capBlack = formatCaptured(mat != null ? mat.capturedByBlack() : null);
        int bal = mat != null ? mat.balance() : 0;
        String advWhite = bal > 0 ? ("+" + bal) : "";
        String advBlack = bal < 0 ? ("+" + (-bal)) : "";

        boolean finishedWithWinner = !room.isActiveGame() && room.winner() != null && !room.winner().isBlank();
        boolean whiteWinner = finishedWithWinner && room.winner().equalsIgnoreCase(room.whitePlayer());
        boolean blackWinner = finishedWithWinner && room.blackPlayer() != null && room.winner().equalsIgnoreCase(room.blackPlayer());

        if (flipped) {
            // Jugador abajo = Negras, Rival arriba = Blancas
            topPlayerBar.update(true, whiteName, capWhite, advWhite, wMs, whiteTurn, whiteWinner);
            bottomPlayerBar.update(false, blackName, capBlack, advBlack, bMs, blackTurn, blackWinner);
        } else {
            // Jugador abajo = Blancas, Rival arriba = Negras
            topPlayerBar.update(false, blackName, capBlack, advBlack, bMs, blackTurn, blackWinner);
            bottomPlayerBar.update(true, whiteName, capWhite, advWhite, wMs, whiteTurn, whiteWinner);
        }
    }

    private static String formatCaptured(List<String> pieces) {
        if (pieces == null || pieces.isEmpty()) return "";
        return String.join(" ", pieces);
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
            historyReplayPanel.updateReplay(history, currentStepIndex, active);
            refreshPlayerBars();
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
            if (isError) {
                showAlertBanner(message);
            } else {
                hideAlertBanner();
                statusBarLabel.setText("●  " + message);
                statusBarLabel.setForeground(UiTheme.STATUS_OK);
            }
        });
    }

    private void showAlertBanner(String message) {
        if (message == null || message.isBlank()) {
            hideAlertBanner();
            return;
        }
        alertLabel.setText("●  " + message.trim());
        alertBannerWrap.setVisible(true);
        alertTimer.restart();
        revalidate();
        repaint();
    }

    private void hideAlertBanner() {
        alertTimer.stop();
        if (alertBannerWrap != null && alertBannerWrap.isVisible()) {
            alertBannerWrap.setVisible(false);
            revalidate();
            repaint();
        }
    }

    private void runOnEdt(Runnable task) {
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }

    /**
     * Barra compacta de jugador (color, nombre, piezas capturadas, ventaja y reloj)
     * anclada directamente encima y debajo del tablero al estilo Chess.com.
     */
    private static class PlayerBar extends UiTheme.RoundedPanel {
        private final JLabel colorDot;
        private final JLabel nameLabel;
        private final JLabel capturedLabel;
        private final JLabel advantageLabel;
        private final UiTheme.PillBadge winnerBadge;
        private final UiTheme.PillBadge clockBadge;

        PlayerBar() {
            super(12, UiTheme.BG_CARD, UiTheme.BORDER_SUBTLE, false);
            setLayout(new BorderLayout(10, 0));
            setBorder(new EmptyBorder(7, 14, 7, 14));

            JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            left.setOpaque(false);

            colorDot = new JLabel("○");
            colorDot.setFont(UiTheme.font(Font.BOLD, 14));
            colorDot.setForeground(UiTheme.TEXT_SECONDARY);

            nameLabel = new JLabel("—");
            nameLabel.setFont(UiTheme.font(Font.BOLD, 13));
            nameLabel.setForeground(UiTheme.TEXT_PRIMARY);

            capturedLabel = new JLabel("");
            capturedLabel.setFont(UiTheme.symbolFont(14));
            capturedLabel.setForeground(UiTheme.TEXT_SECONDARY);

            advantageLabel = new JLabel("");
            advantageLabel.setFont(UiTheme.font(Font.BOLD, 12));
            advantageLabel.setForeground(UiTheme.STATUS_OK);

            winnerBadge = UiTheme.createBadge("Ganador", UiTheme.ACCENT_BRAND, Color.WHITE);
            winnerBadge.setIcon(UiTheme.createCrownIcon(Color.WHITE, 12));
            winnerBadge.setIconTextGap(5);
            winnerBadge.setFont(UiTheme.font(Font.BOLD, 11));
            winnerBadge.setBorder(new EmptyBorder(3, 9, 3, 9));
            winnerBadge.setVisible(false);

            left.add(colorDot);
            left.add(nameLabel);
            left.add(winnerBadge);
            left.add(capturedLabel);
            left.add(advantageLabel);

            clockBadge = UiTheme.createBadge("10:00", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
            clockBadge.setFont(new Font("Consolas", Font.BOLD, 14));
            clockBadge.setVisible(false);

            add(left, BorderLayout.CENTER);
            add(clockBadge, BorderLayout.EAST);
        }

        void setEmpty(String placeholderName) {
            colorDot.setText("○");
            nameLabel.setText(placeholderName);
            capturedLabel.setText("");
            advantageLabel.setText("");
            winnerBadge.setVisible(false);
            clockBadge.setVisible(false);
        }

        void update(boolean isWhiteSide, String name, String captured, String advantage, long clockMs, boolean running, boolean isWinner) {
            colorDot.setText(isWhiteSide ? "○" : "●");
            colorDot.setForeground(isWhiteSide ? UiTheme.ACCENT_CODE_TEXT : UiTheme.TEXT_PRIMARY);
            nameLabel.setText(name);
            capturedLabel.setText(captured);
            advantageLabel.setText(advantage);
            winnerBadge.setVisible(isWinner);

            if (clockMs >= 0) {
                clockBadge.setText(formatClock(clockMs));
                Color bg = (running && clockMs <= 30_000)
                        ? UiTheme.ACCENT_ROSE
                        : (running ? UiTheme.ACCENT_BRAND : UiTheme.BG_SUBCARD);
                Color fg = running ? Color.WHITE : UiTheme.TEXT_PRIMARY;
                clockBadge.setPillStyle(bg, fg);
                clockBadge.setVisible(true);
            } else {
                clockBadge.setVisible(false);
            }
        }
    }
}
