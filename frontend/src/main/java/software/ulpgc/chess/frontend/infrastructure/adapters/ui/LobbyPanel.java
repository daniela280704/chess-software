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
 * Panel de Lobby limpio, compacto y con paleta armoniosa Marfil & Nogal:
 * crear nueva sala (con control de tiempo), unirse por código y tabla de salas e histórico.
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

        // ---- Tarjetas superiores compactas en 1 fila (sin barras gigantes de colores) ----
        topGrid = new JPanel(new GridLayout(1, 2, 14, 12));
        topGrid.setOpaque(false);

        // Tarjeta 1: Nueva sala (nombre + reloj + botón en línea)
        UiTheme.RoundedPanel createCard = UiTheme.createCard("NUEVA SALA");
        roomNameField = UiTheme.createTextField("", "Nombre de la sala (ej. Partida IS2)");
        timeControlCombo = new JComboBox<>(TIME_CONTROLS);
        timeControlCombo.setFont(UiTheme.font(Font.PLAIN, 12));
        timeControlCombo.setBackground(UiTheme.BG_INPUT);
        timeControlCombo.setForeground(UiTheme.TEXT_PRIMARY);
        timeControlCombo.setPreferredSize(new Dimension(126, 36));

        UiTheme.ModernButton createBtn = UiTheme.createButton("+ Crear", UiTheme.ACCENT_BRAND);
        createBtn.setPreferredSize(new Dimension(92, 36));
        createBtn.addActionListener(e -> {
            TimeControlOption tc = (TimeControlOption) timeControlCombo.getSelectedItem();
            long initialSec = tc != null ? tc.initialSeconds() : 600;
            long incSec = tc != null ? tc.incrementSeconds() : 0;
            controller.dispatch(() -> controller.createRoom(roomNameField.getText(), initialSec, incSec));
        });

        JPanel createRight = new JPanel(new BorderLayout(8, 0));
        createRight.setOpaque(false);
        createRight.add(timeControlCombo, BorderLayout.WEST);
        createRight.add(createBtn, BorderLayout.EAST);

        JPanel createRow = new JPanel(new BorderLayout(8, 0));
        createRow.setOpaque(false);
        createRow.add(roomNameField, BorderLayout.CENTER);
        createRow.add(createRight, BorderLayout.EAST);
        createCard.add(createRow, BorderLayout.CENTER);

        // Tarjeta 2: Unirse por código (campo + botones en línea)
        UiTheme.RoundedPanel codeCard = UiTheme.createCard("UNIRSE POR CÓDIGO");
        codeField = UiTheme.createTextField("", "Código de 6 caracteres (ej. FJ3ETY)");

        UiTheme.ModernButton joinCodeBtn = UiTheme.createButton("Jugar", UiTheme.ACCENT_BRAND);
        joinCodeBtn.setPreferredSize(new Dimension(84, 36));
        joinCodeBtn.addActionListener(e ->
                controller.dispatch(() -> controller.joinRoomByCode(codeField.getText(), false)));

        UiTheme.ModernButton spectateCodeBtn = UiTheme.createSoftButton("Espectar", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        spectateCodeBtn.setPreferredSize(new Dimension(92, 36));
        spectateCodeBtn.addActionListener(e ->
                controller.dispatch(() -> controller.joinRoomByCode(codeField.getText(), true)));

        JPanel codeRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        codeRight.setOpaque(false);
        codeRight.add(joinCodeBtn);
        codeRight.add(spectateCodeBtn);

        JPanel codeRow = new JPanel(new BorderLayout(8, 0));
        codeRow.setOpaque(false);
        codeRow.add(codeField, BorderLayout.CENTER);
        codeRow.add(codeRight, BorderLayout.EAST);
        codeCard.add(codeRow, BorderLayout.CENTER);

        topGrid.add(createCard);
        topGrid.add(codeCard);
        add(topGrid, BorderLayout.NORTH);

        // ---- Tarjeta central con cabecera (título + Actualizar) y tabla ----
        UiTheme.RoundedPanel tableCard = new UiTheme.RoundedPanel(16, UiTheme.BG_CARD, UiTheme.BORDER_SUBTLE, true);
        tableCard.setLayout(new BorderLayout(10, 10));
        tableCard.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel tableHeaderRow = new JPanel(new BorderLayout());
        tableHeaderRow.setOpaque(false);

        JLabel tableTitle = new JLabel("SALAS DISPONIBLES E HISTÓRICO");
        tableTitle.setFont(UiTheme.font(Font.BOLD, 11));
        tableTitle.setForeground(UiTheme.TEXT_SECONDARY);

        UiTheme.ModernButton refreshBtn = UiTheme.createSoftButton("Actualizar", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        refreshBtn.setBorder(new EmptyBorder(5, 12, 5, 12));
        refreshBtn.setFont(UiTheme.font(Font.BOLD, 11));
        refreshBtn.addActionListener(e -> controller.dispatch(controller::refreshRooms));

        tableHeaderRow.add(tableTitle, BorderLayout.WEST);
        tableHeaderRow.add(refreshBtn, BorderLayout.EAST);
        tableCard.add(tableHeaderRow, BorderLayout.NORTH);

        String[] columns = {"Código", "Sala", "Blancas", "Negras", "Reloj", "Estado", "Jugadas", "Ganador"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        roomsTable = new JTable(tableModel);
        roomsTable.setRowHeight(40);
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

        // Barra inferior: 1 botón primario (Nogal) + 2 secundarios (Piedra suave)
        JPanel actionsBar = new JPanel(new UiTheme.WrapLayout(FlowLayout.RIGHT, 8, 4));
        actionsBar.setOpaque(false);

        UiTheme.ModernButton replaySelectedBtn = UiTheme.createSoftButton("Histórico / Replay", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        replaySelectedBtn.addActionListener(e -> withSelectedRoom(room ->
                controller.dispatch(() -> controller.openHistoryReplay(room.id()))));

        UiTheme.ModernButton spectateSelectedBtn = UiTheme.createSoftButton("Espectar", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        spectateSelectedBtn.addActionListener(e -> withSelectedRoom(room ->
                controller.dispatch(() -> controller.joinRoom(room.id(), true))));

        UiTheme.ModernButton joinSelectedBtn = UiTheme.createButton("Entrar a jugar", UiTheme.ACCENT_BRAND);
        joinSelectedBtn.addActionListener(e -> withSelectedRoom(room ->
                controller.dispatch(() -> controller.joinRoom(room.id(), false))));

        actionsBar.add(replaySelectedBtn);
        actionsBar.add(spectateSelectedBtn);
        actionsBar.add(joinSelectedBtn);
        tableCard.add(actionsBar, BorderLayout.SOUTH);

        add(tableCard, BorderLayout.CENTER);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                boolean shouldBeCompact = getWidth() > 0 && getWidth() < 860;
                if (shouldBeCompact != compactMode) {
                    compactMode = shouldBeCompact;
                    topGrid.setLayout(compactMode
                            ? new GridLayout(2, 1, 10, 10)
                            : new GridLayout(1, 2, 14, 12));
                    revalidate();
                    repaint();
                }
            }
        });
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
            label.setBackground(isSelected ? UiTheme.TABLE_SELECT_BG : (row % 2 == 0 ? UiTheme.BG_CARD : UiTheme.BG_ALT_ROW));

            if (column == 0) {
                label.setForeground(UiTheme.ACCENT_CODE_TEXT);
            } else if (column == 5 && value != null) {
                String st = value.toString();
                label.setFont(UiTheme.font(Font.BOLD, 11));
                label.setForeground(switch (st) {
                    case "IN_PROGRESS" -> UiTheme.ACCENT_EMERALD;
                    case "WAITING" -> UiTheme.ACCENT_CODE_TEXT;
                    case "CHECK", "CHECKMATE", "TIMEOUT", "ABANDONED" -> UiTheme.ACCENT_ROSE;
                    default -> UiTheme.TEXT_SECONDARY;
                });
                label.setText(switch (st) {
                    case "IN_PROGRESS" -> "● En curso";
                    case "WAITING" -> "○ Esperando";
                    case "CHECK" -> "▲ Jaque";
                    case "CHECKMATE" -> "★ Jaque mate";
                    case "RESIGNED" -> "■ Rendición";
                    case "STALEMATE" -> "◆ Ahogado";
                    case "DRAW" -> "═ Tablas";
                    case "TIMEOUT" -> "▲ Tiempo";
                    case "ABANDONED" -> "✕ Abandono";
                    default -> st;
                });
            } else if (column == 3 && "Esperando rival...".equals(value)) {
                label.setForeground(UiTheme.TEXT_MUTED);
            } else {
                label.setForeground(UiTheme.TEXT_PRIMARY);
            }
            return label;
        }
    }
}
