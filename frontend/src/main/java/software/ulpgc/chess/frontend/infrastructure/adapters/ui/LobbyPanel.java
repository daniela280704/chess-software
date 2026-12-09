package software.ulpgc.chess.frontend.infrastructure.adapters.ui;

import software.ulpgc.chess.frontend.architecture.model.FrontendModels.RoomView;
import software.ulpgc.chess.frontend.architecture.usecases.ChessClientController;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;

/**
 * Panel de Lobby moderno y adaptable con autenticación por cuenta/contraseña,
 * selector de control de tiempo, unión por código y tabla de salas e histórico.
 */
public class LobbyPanel extends JPanel {

    private record TimeControlOption(String label, long initialSeconds, long incrementSeconds) {
        @Override
        public String toString() {
            return label;
        }
    }

    private static final TimeControlOption[] TIME_CONTROLS = {
            new TimeControlOption("10+0 Rápida", 600, 0),
            new TimeControlOption("5+0 Blitz", 300, 0),
            new TimeControlOption("3+2 Blitz", 180, 2),
            new TimeControlOption("15+10 Clásica", 900, 10),
            new TimeControlOption("Sin reloj", 0, 0)
    };

    private final ChessClientController controller;
    private final JPanel topGrid;
    private final UiTheme.ModernTextField userField;
    private final JPasswordField passwordField;
    private final JLabel authStateLabel;
    private final UiTheme.ModernButton loginBtn;
    private final UiTheme.ModernButton registerBtn;
    private final UiTheme.ModernButton logoutBtn;
    private final UiTheme.ModernTextField roomNameField;
    private final JComboBox<TimeControlOption> timeControlCombo;
    private final UiTheme.ModernTextField codeField;
    private final DefaultTableModel tableModel;
    private final JTable roomsTable;
    private List<RoomView> currentRooms = List.of();
    private boolean compactMode = false;

    public LobbyPanel(ChessClientController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(14, 14));
        setBackground(UiTheme.BG_CANVAS);
        setBorder(new EmptyBorder(16, 18, 16, 18));

        // ---- Tarjetas superiores (1x3 en pantalla ancha, 3x1 en compacta) ----
        topGrid = new JPanel(new GridLayout(1, 3, 14, 14));
        topGrid.setOpaque(false);

        // Tarjeta 1: Cuenta y sesión (Usuario + Contraseña + Entrar / Registrar / Salir)
        UiTheme.RoundedPanel userCard = UiTheme.createCard("CUENTA Y SESIÓN");
        userField = UiTheme.createTextField(controller.username(), "Usuario...");
        passwordField = new JPasswordField();
        passwordField.setFont(UiTheme.font(Font.PLAIN, 13));
        passwordField.setBackground(UiTheme.BG_INPUT);
        passwordField.setForeground(UiTheme.TEXT_PRIMARY);
        passwordField.setCaretColor(UiTheme.TEXT_PRIMARY);
        passwordField.setToolTipText("Contraseña (opcional en modo invitado; obligatoria para cuentas registradas)");
        passwordField.putClientProperty("JTextField.placeholderText", "Contraseña...");
        passwordField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER_SUBTLE, 1, true),
                new EmptyBorder(6, 10, 6, 10)
        ));

        authStateLabel = new JLabel("○ Modo invitado (" + controller.username() + ")");
        authStateLabel.setFont(UiTheme.font(Font.PLAIN, 11));
        authStateLabel.setForeground(UiTheme.TEXT_MUTED);

        JPanel authInputs = new JPanel(new GridLayout(2, 1, 0, 6));
        authInputs.setOpaque(false);
        authInputs.add(userField);
        authInputs.add(passwordField);

        JPanel authCenter = new JPanel(new BorderLayout(0, 4));
        authCenter.setOpaque(false);
        authCenter.add(authInputs, BorderLayout.CENTER);
        authCenter.add(authStateLabel, BorderLayout.SOUTH);

        JPanel authButtons = new JPanel(new GridLayout(1, 3, 6, 0));
        authButtons.setOpaque(false);
        loginBtn = UiTheme.createButton("Entrar", UiTheme.ACCENT_INDIGO);
        loginBtn.addActionListener(e -> {
            String pwd = new String(passwordField.getPassword());
            if (pwd.isBlank()) {
                controller.setUsername(userField.getText());
                controller.refreshRooms();
            } else if (controller.login(userField.getText(), pwd)) {
                passwordField.setText("");
                controller.refreshRooms();
            }
        });
        registerBtn = UiTheme.createSoftButton("Registrar", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        registerBtn.addActionListener(e -> {
            String pwd = new String(passwordField.getPassword());
            if (controller.register(userField.getText(), pwd)) {
                passwordField.setText("");
                controller.refreshRooms();
            }
        });
        logoutBtn = UiTheme.createSoftButton("Salir", UiTheme.BG_SUBCARD, UiTheme.ACCENT_ROSE);
        logoutBtn.setEnabled(false);
        logoutBtn.addActionListener(e -> controller.dispatch(controller::logout));

        authButtons.add(loginBtn);
        authButtons.add(registerBtn);
        authButtons.add(logoutBtn);

        userCard.add(authCenter, BorderLayout.CENTER);
        userCard.add(authButtons, BorderLayout.SOUTH);

        // Tarjeta 2: Crear sala + Control de tiempo
        UiTheme.RoundedPanel createCard = UiTheme.createCard("CREAR NUEVA SALA");
        roomNameField = UiTheme.createTextField("Partida IS2", "Nombre de la sala...");
        timeControlCombo = new JComboBox<>(TIME_CONTROLS);
        timeControlCombo.setFont(UiTheme.font(Font.PLAIN, 12));
        timeControlCombo.setBackground(UiTheme.BG_INPUT);
        timeControlCombo.setForeground(UiTheme.TEXT_PRIMARY);

        JPanel createInputs = new JPanel(new GridLayout(2, 1, 0, 6));
        createInputs.setOpaque(false);
        createInputs.add(roomNameField);
        createInputs.add(timeControlCombo);

        UiTheme.ModernButton createBtn = UiTheme.createButton("+ Crear Sala", UiTheme.ACCENT_EMERALD);
        createBtn.addActionListener(e -> {
            syncGuestUsernameIfNeeded();
            TimeControlOption tc = (TimeControlOption) timeControlCombo.getSelectedItem();
            long initialSec = tc != null ? tc.initialSeconds() : 600;
            long incSec = tc != null ? tc.incrementSeconds() : 0;
            controller.dispatch(() -> controller.createRoom(roomNameField.getText(), initialSec, incSec));
        });
        createCard.add(createInputs, BorderLayout.CENTER);
        createCard.add(createBtn, BorderLayout.SOUTH);

        // Tarjeta 3: Unirse por código
        UiTheme.RoundedPanel codeCard = UiTheme.createCard("UNIRSE POR CÓDIGO");
        codeField = UiTheme.createTextField("", "Código de 6 caracteres (ej. FJ3ETY)");
        JPanel codeButtons = new JPanel(new GridLayout(1, 2, 8, 0));
        codeButtons.setOpaque(false);
        UiTheme.ModernButton joinCodeBtn = UiTheme.createButton("Jugar", UiTheme.ACCENT_INDIGO);
        joinCodeBtn.addActionListener(e -> {
            syncGuestUsernameIfNeeded();
            controller.dispatch(() -> controller.joinRoomByCode(codeField.getText(), false));
        });
        UiTheme.ModernButton spectateCodeBtn = UiTheme.createButton("Espectar", UiTheme.ACCENT_VIOLET);
        spectateCodeBtn.addActionListener(e -> {
            syncGuestUsernameIfNeeded();
            controller.dispatch(() -> controller.joinRoomByCode(codeField.getText(), true));
        });
        codeButtons.add(joinCodeBtn);
        codeButtons.add(spectateCodeBtn);
        codeCard.add(codeField, BorderLayout.CENTER);
        codeCard.add(codeButtons, BorderLayout.SOUTH);

        topGrid.add(userCard);
        topGrid.add(createCard);
        topGrid.add(codeCard);
        add(topGrid, BorderLayout.NORTH);

        // ---- Tarjeta central con tabla moderna minimalista ----
        UiTheme.RoundedPanel tableCard = UiTheme.createCard("SALAS DISPONIBLES E HISTÓRICO");

        String[] columns = {"Código", "Sala", "Blancas", "Negras", "Reloj", "Estado", "Jugadas", "Ganador"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        roomsTable = new JTable(tableModel);
        roomsTable.setRowHeight(38);
        roomsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        roomsTable.setBackground(UiTheme.BG_CARD);
        roomsTable.setForeground(UiTheme.TEXT_PRIMARY);
        roomsTable.setShowVerticalLines(false);
        roomsTable.setShowHorizontalLines(true);
        roomsTable.setGridColor(new Color(238, 231, 220));
        roomsTable.setIntercellSpacing(new Dimension(0, 1));
        roomsTable.setSelectionBackground(UiTheme.TABLE_SELECT_BG);
        roomsTable.setSelectionForeground(UiTheme.TEXT_PRIMARY);
        roomsTable.setFillsViewportHeight(true);
        roomsTable.setFont(UiTheme.font(Font.PLAIN, 13));

        roomsTable.getTableHeader().setBackground(UiTheme.BG_SUBCARD);
        roomsTable.getTableHeader().setForeground(UiTheme.TEXT_SECONDARY);
        roomsTable.getTableHeader().setFont(UiTheme.font(Font.BOLD, 12));
        roomsTable.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER_SUBTLE));
        roomsTable.getTableHeader().setPreferredSize(new Dimension(0, 34));
        roomsTable.setDefaultRenderer(Object.class, new ModernTableCellRenderer());

        JScrollPane scroll = new JScrollPane(roomsTable);
        scroll.getViewport().setBackground(UiTheme.BG_CARD);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(234, 226, 214), 1, true));
        tableCard.add(scroll, BorderLayout.CENTER);

        // Barra inferior adaptable con WrapLayout
        JPanel actionsBar = new JPanel(new UiTheme.WrapLayout(FlowLayout.RIGHT, 8, 6));
        actionsBar.setOpaque(false);

        UiTheme.ModernButton refreshBtn = UiTheme.createSoftButton("Actualizar", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        refreshBtn.addActionListener(e -> controller.dispatch(controller::refreshRooms));

        UiTheme.ModernButton joinSelectedBtn = UiTheme.createButton("Entrar a jugar", UiTheme.ACCENT_INDIGO);
        joinSelectedBtn.addActionListener(e -> withSelectedRoom(room -> {
            syncGuestUsernameIfNeeded();
            controller.dispatch(() -> controller.joinRoom(room.id(), false));
        }));

        UiTheme.ModernButton spectateSelectedBtn = UiTheme.createButton("Espectar", UiTheme.ACCENT_VIOLET);
        spectateSelectedBtn.addActionListener(e -> withSelectedRoom(room -> {
            syncGuestUsernameIfNeeded();
            controller.dispatch(() -> controller.joinRoom(room.id(), true));
        }));

        UiTheme.ModernButton replaySelectedBtn = UiTheme.createButton("Histórico / Replay", UiTheme.ACCENT_AMBER);
        replaySelectedBtn.addActionListener(e -> withSelectedRoom(room ->
                controller.dispatch(() -> controller.openHistoryReplay(room.id()))));

        actionsBar.add(refreshBtn);
        actionsBar.add(joinSelectedBtn);
        actionsBar.add(spectateSelectedBtn);
        actionsBar.add(replaySelectedBtn);
        tableCard.add(actionsBar, BorderLayout.SOUTH);

        add(tableCard, BorderLayout.CENTER);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                boolean shouldBeCompact = getWidth() > 0 && getWidth() < 760;
                if (shouldBeCompact != compactMode) {
                    compactMode = shouldBeCompact;
                    topGrid.setLayout(compactMode
                            ? new GridLayout(3, 1, 10, 10)
                            : new GridLayout(1, 3, 14, 14));
                    revalidate();
                    repaint();
                }
            }
        });
    }

    private void syncGuestUsernameIfNeeded() {
        if (!controller.isAuthenticated()) {
            controller.setUsername(userField.getText());
        }
    }

    public void updateAuthState(String username, boolean authenticated) {
        userField.setText(username);
        logoutBtn.setEnabled(authenticated);
        if (authenticated) {
            authStateLabel.setText("● Sesión autenticada (" + username + ")");
            authStateLabel.setForeground(UiTheme.ACCENT_EMERALD);
        } else {
            authStateLabel.setText("○ Modo invitado (" + username + ")");
            authStateLabel.setForeground(UiTheme.TEXT_MUTED);
        }
    }

    public void updateRooms(List<RoomView> rooms) {
        this.currentRooms = rooms != null ? rooms : List.of();
        tableModel.setRowCount(0);
        for (RoomView room : this.currentRooms) {
            String clockLabel = room.hasClock()
                    ? (room.initialTimeSeconds() / 60) + "+" + room.incrementSeconds()
                    : "Sin reloj";
            tableModel.addRow(new Object[]{
                    room.code(),
                    room.name(),
                    room.whitePlayer(),
                    room.blackPlayer() != null ? room.blackPlayer() : "Esperando rival...",
                    clockLabel,
                    room.status(),
                    room.moves() != null ? room.moves().size() : 0,
                    room.winner() != null ? room.winner() : "—"
            });
        }
    }

    private void withSelectedRoom(java.util.function.Consumer<RoomView> action) {
        int row = roomsTable.getSelectedRow();
        if (row < 0 || row >= currentRooms.size()) {
            JOptionPane.showMessageDialog(this, "Selecciona una sala de la tabla primero.", "Aviso", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        action.accept(currentRooms.get(row));
    }

    private static class ModernTableCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            label.setBorder(new EmptyBorder(0, 10, 0, 10));
            label.setFont(column == 0 ? UiTheme.font(Font.BOLD, 13) : UiTheme.font(Font.PLAIN, 13));

            if (!isSelected) {
                label.setBackground(row % 2 == 0 ? UiTheme.BG_CARD : UiTheme.BG_ALT_ROW);
                if (column == 0) {
                    label.setForeground(UiTheme.ACCENT_CODE_TEXT);
                } else if (column == 5 && value != null) {
                    String st = value.toString();
                    label.setFont(UiTheme.font(Font.BOLD, 11));
                    label.setForeground(switch (st) {
                        case "IN_PROGRESS" -> UiTheme.ACCENT_EMERALD;
                        case "WAITING" -> UiTheme.ACCENT_AMBER;
                        case "CHECK", "CHECKMATE", "TIMEOUT", "ABANDONED" -> UiTheme.ACCENT_ROSE;
                        default -> UiTheme.TEXT_SECONDARY;
                    });
                    label.setText(switch (st) {
                        case "IN_PROGRESS" -> "● EN CURSO";
                        case "WAITING" -> "○ ESPERANDO";
                        case "CHECK" -> "▲ JAQUE";
                        case "CHECKMATE" -> "★ JAQUE MATE";
                        case "RESIGNED" -> "■ RENDICIÓN";
                        case "STALEMATE" -> "◆ AHOGADO";
                        case "DRAW" -> "═ TABLAS";
                        case "TIMEOUT" -> "▲ TIEMPO";
                        case "ABANDONED" -> "✕ ABANDONO";
                        default -> st;
                    });
                } else if (column == 3 && "Esperando rival...".equals(value)) {
                    label.setForeground(UiTheme.TEXT_MUTED);
                } else {
                    label.setForeground(UiTheme.TEXT_PRIMARY);
                }
            } else {
                label.setBackground(UiTheme.TABLE_SELECT_BG);
                label.setForeground(UiTheme.TEXT_PRIMARY);
            }
            return label;
        }
    }
}
