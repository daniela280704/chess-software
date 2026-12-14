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
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * Vista dedicada al Histórico de partidas registradas, separada de las salas activas
 * del Lobby, con filtros y apertura directa del Modo Replay.
 */
public class HistoryListPanel extends JPanel {

    private enum Filter { ALL, FINISHED, ACTIVE }

    private final ChessClientController controller;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JScrollPane tableScroll;
    private final UiTheme.ModernButton filterAllBtn;
    private final UiTheme.ModernButton filterFinishedBtn;
    private final UiTheme.ModernButton filterActiveBtn;

    private static final int[] COL_WIDTHS = {84, 154, 136, 54, 112, 64, 72};
    private static final int MIN_TABLE_WIDTH = 620;

    private List<RoomView> allRooms = List.of();
    private List<RoomView> filteredRooms = List.of();
    private Filter activeFilter = Filter.ALL;

    public HistoryListPanel(ChessClientController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(14, 14));
        setBackground(UiTheme.BG_CANVAS);
        setBorder(new EmptyBorder(18, 20, 18, 20));

        UiTheme.RoundedPanel card = new UiTheme.RoundedPanel(16, UiTheme.BG_CARD, UiTheme.BORDER_SUBTLE, true);
        card.setLayout(new BorderLayout(12, 12));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        // ---- Cabecera en 2 filas (evita cualquier solape al estrechar la ventana) ----
        JPanel topBar = new JPanel();
        topBar.setLayout(new BoxLayout(topBar, BoxLayout.Y_AXIS));
        topBar.setOpaque(false);

        JPanel titleRow = new JPanel(new BorderLayout(10, 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);
        JLabel title = new JLabel("HISTÓRICO DE PARTIDAS");
        title.setFont(UiTheme.font(Font.BOLD, 14));
        title.setForeground(UiTheme.TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Haz doble clic o pulsa «Abrir Replay» para reproducir cualquier partida jugada");
        subtitle.setFont(UiTheme.font(Font.PLAIN, 12));
        subtitle.setForeground(UiTheme.TEXT_SECONDARY);
        titleBox.add(title);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(subtitle);

        UiTheme.ModernButton refreshBtn = UiTheme.createSoftButton("Actualizar", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        refreshBtn.setBorder(new EmptyBorder(6, 12, 6, 12));
        refreshBtn.setFont(UiTheme.font(Font.BOLD, 11));
        refreshBtn.addActionListener(e -> controller.dispatch(controller::refreshRooms));
        JPanel refreshWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        refreshWrap.setOpaque(false);
        refreshWrap.add(refreshBtn);

        titleRow.add(titleBox, BorderLayout.CENTER);
        titleRow.add(refreshWrap, BorderLayout.EAST);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        controls.setOpaque(false);
        controls.setAlignmentX(Component.LEFT_ALIGNMENT);

        filterAllBtn = createFilterPill("Todas", true);
        filterFinishedBtn = createFilterPill("Finalizadas", false);
        filterActiveBtn = createFilterPill("En curso", false);

        filterAllBtn.addActionListener(e -> setFilter(Filter.ALL));
        filterFinishedBtn.addActionListener(e -> setFilter(Filter.FINISHED));
        filterActiveBtn.addActionListener(e -> setFilter(Filter.ACTIVE));

        controls.add(filterAllBtn);
        controls.add(filterFinishedBtn);
        controls.add(filterActiveBtn);

        topBar.add(titleRow);
        topBar.add(Box.createVerticalStrut(8));
        topBar.add(controls);
        card.add(topBar, BorderLayout.NORTH);

        // ---- Tabla de partidas ----
        String[] cols = {"Código", "Sala", "Jugadores", "Reloj", "Resultado", "Jugadas", "Ganador"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(42);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setBackground(UiTheme.BG_CARD);
        table.setForeground(UiTheme.TEXT_PRIMARY);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(238, 231, 220));
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(UiTheme.TABLE_SELECT_BG);
        table.setSelectionForeground(UiTheme.TEXT_PRIMARY);
        table.setFillsViewportHeight(true);
        table.setFont(UiTheme.font(Font.PLAIN, 13));

        table.getTableHeader().setBackground(UiTheme.BG_SUBCARD);
        table.getTableHeader().setForeground(UiTheme.TEXT_SECONDARY);
        table.getTableHeader().setFont(UiTheme.font(Font.BOLD, 12));
        table.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER_SUBTLE));
        table.getTableHeader().setPreferredSize(new Dimension(0, 34));
        table.setDefaultRenderer(Object.class, new HistoryCellRenderer());
        applyColumnWidths();

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    openSelectedReplay();
                }
            }
        });

        tableScroll = new JScrollPane(table);
        tableScroll.getViewport().setBackground(UiTheme.BG_CARD);
        tableScroll.setBorder(BorderFactory.createLineBorder(new Color(234, 226, 214), 1, true));
        tableScroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                updateTableResizeMode();
            }
        });
        card.add(tableScroll, BorderLayout.CENTER);

        // ---- Barra inferior ----
        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        bottomBar.setOpaque(false);

        UiTheme.ModernButton openReplayBtn = UiTheme.createButton("Abrir Replay", UiTheme.ACCENT_BRAND);
        openReplayBtn.addActionListener(e -> openSelectedReplay());
        bottomBar.add(openReplayBtn);
        card.add(bottomBar, BorderLayout.SOUTH);

        add(card, BorderLayout.CENTER);
    }

    private void applyColumnWidths() {
        for (int i = 0; i < COL_WIDTHS.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(COL_WIDTHS[i]);
            table.getColumnModel().getColumn(i).setMinWidth(Math.min(54, COL_WIDTHS[i]));
        }
    }

    private void updateTableResizeMode() {
        int vpWidth = tableScroll.getViewport().getWidth();
        if (vpWidth <= 0) return;
        int desired = vpWidth < MIN_TABLE_WIDTH ? JTable.AUTO_RESIZE_OFF : JTable.AUTO_RESIZE_ALL_COLUMNS;
        if (table.getAutoResizeMode() != desired) {
            table.setAutoResizeMode(desired);
            applyColumnWidths();
        }
    }

    public void updateRooms(List<RoomView> rooms) {
        this.allRooms = rooms != null ? rooms : List.of();
        applyFilter();
    }

    private void setFilter(Filter filter) {
        this.activeFilter = filter;
        styleFilterPill(filterAllBtn, filter == Filter.ALL);
        styleFilterPill(filterFinishedBtn, filter == Filter.FINISHED);
        styleFilterPill(filterActiveBtn, filter == Filter.ACTIVE);
        applyFilter();
    }

    private void applyFilter() {
        this.filteredRooms = allRooms.stream().filter(r -> switch (activeFilter) {
            case ALL -> true;
            case FINISHED -> !r.isActiveGame() && !"WAITING".equals(r.status());
            case ACTIVE -> r.isActiveGame();
        }).toList();

        tableModel.setRowCount(0);
        for (RoomView room : filteredRooms) {
            String players = room.whitePlayer() + " vs " + (room.blackPlayer() != null ? room.blackPlayer() : "Esperando...");
            String clock = room.hasClock() ? (room.initialTimeSeconds() / 60) + "+" + room.incrementSeconds() : "Sin reloj";
            String outcome = formatOutcome(room);
            tableModel.addRow(new Object[]{
                    room.code(),
                    room.name(),
                    players,
                    clock,
                    outcome,
                    room.moves() != null ? room.moves().size() : 0,
                    room.winner() != null ? room.winner() : "—"
            });
        }
    }

    private void openSelectedReplay() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= filteredRooms.size()) {
            JOptionPane.showMessageDialog(this, "Selecciona una partida de la tabla primero.", "Aviso", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        RoomView selected = filteredRooms.get(row);
        controller.dispatch(() -> controller.openHistoryReplay(selected.id()));
    }

    private String formatOutcome(RoomView room) {
        if (room.resultReason() != null && !room.resultReason().isBlank()) {
            return room.resultReason();
        }
        return switch (room.status()) {
            case "IN_PROGRESS" -> "● En curso";
            case "WAITING" -> "○ Esperando";
            case "CHECK" -> "▲ Jaque";
            case "CHECKMATE" -> "★ Jaque mate";
            case "RESIGNED" -> "■ Rendición";
            case "STALEMATE" -> "◆ Ahogado";
            case "DRAW" -> "═ Tablas";
            case "TIMEOUT" -> "▲ Tiempo agotado";
            case "ABANDONED" -> "✕ Abandono";
            default -> room.status();
        };
    }

    private UiTheme.ModernButton createFilterPill(String text, boolean active) {
        UiTheme.ModernButton btn = UiTheme.createSoftButton(text,
                active ? UiTheme.ACCENT_BRAND : UiTheme.BG_SUBCARD,
                active ? Color.WHITE : UiTheme.TEXT_SECONDARY);
        btn.setBorder(new EmptyBorder(6, 12, 6, 12));
        btn.setFont(UiTheme.font(Font.BOLD, 11));
        return btn;
    }

    private void styleFilterPill(UiTheme.ModernButton btn, boolean active) {
        btn.setButtonColors(
                active ? UiTheme.ACCENT_BRAND : UiTheme.BG_SUBCARD,
                active ? Color.WHITE : UiTheme.TEXT_SECONDARY
        );
    }

    private static class HistoryCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            label.setBorder(new EmptyBorder(0, 10, 0, 10));
            label.setFont(column == 0 ? UiTheme.font(Font.BOLD, 13) : UiTheme.font(Font.PLAIN, 13));
            label.setBackground(isSelected ? UiTheme.TABLE_SELECT_BG : (row % 2 == 0 ? UiTheme.BG_CARD : UiTheme.BG_ALT_ROW));
            if (column == 0) {
                label.setForeground(UiTheme.ACCENT_CODE_TEXT);
            } else if (column == 4) {
                label.setFont(UiTheme.font(Font.BOLD, 12));
                String text = value != null ? value.toString() : "";
                if (text.contains("En curso")) {
                    label.setForeground(UiTheme.ACCENT_EMERALD);
                } else if (text.contains("mate") || text.contains("Tiempo") || text.contains("Abandono")) {
                    label.setForeground(UiTheme.ACCENT_ROSE);
                } else {
                    label.setForeground(UiTheme.TEXT_SECONDARY);
                }
            } else {
                label.setForeground(UiTheme.TEXT_PRIMARY);
            }
            return label;
        }
    }
}
