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
 * Panel de Lobby estilo Chess.com en 2 columnas asimétricas (paleta Marfil & Nogal):
 * - Izquierda: salas disponibles y en curso con filtros rápidos y doble clic.
 * - Derecha: tarjeta "Nueva partida" con rejilla visual de tiempos + "Unirse por código".
 */
public class LobbyPanel extends JPanel {

    private enum RoomFilter { ALL, WAITING, LIVE }

    private record TimeControlPreset(String label, long initialSeconds, long incrementSeconds) {}

    private static final TimeControlPreset[] PRESETS = {
            new TimeControlPreset("1+0 Bullet", 60, 0),
            new TimeControlPreset("3+2 Blitz", 180, 2),
            new TimeControlPreset("5+0 Blitz", 300, 0),
            new TimeControlPreset("10+0 Rápida", 600, 0),
            new TimeControlPreset("15+10 Clásica", 900, 10),
            new TimeControlPreset("Sin reloj", 0, 0)
    };

    private final ChessClientController controller;
    private final UiTheme.ModernTextField roomNameField;
    private final UiTheme.ModernTextField codeField;
    private final UiTheme.ModernButton[] presetButtons = new UiTheme.ModernButton[PRESETS.length];
    private final UiTheme.ModernButton filterAllBtn;
    private final UiTheme.ModernButton filterWaitingBtn;
    private final UiTheme.ModernButton filterLiveBtn;
    private final DefaultTableModel tableModel;
    private final JTable roomsTable;
    private final JScrollPane tableScroll;
    private final UiTheme.RoundedPanel tableCard;
    private final UiTheme.RoundedPanel newGameCard;
    private final UiTheme.RoundedPanel joinCodeCard;
    private final JPanel rightColumn;
    private final JPanel compactBody;
    private final JScrollPane compactScroll;
    private final JPanel compactCardsRow;

    private static final int[] COL_WIDTHS = {84, 174, 70, 70, 64, 108, 72};
    private static final int MIN_TABLE_WIDTH = 576;

    private int selectedPresetIndex = 3; // 10+0 Rápida por defecto
    private RoomFilter currentFilter = RoomFilter.ALL;
    private List<RoomView> allRooms = List.of();
    private List<RoomView> visibleRooms = List.of();
    private int layoutMode = -1; // 0 = ancho (2 cols), 1 = compacto (tabla arriba + tarjetas lado a lado), 2 = estrecho (todo apilado)

    public LobbyPanel(ChessClientController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(16, 0));
        setBackground(UiTheme.BG_CANVAS);
        setBorder(new EmptyBorder(16, 18, 16, 18));

        // ============================================================
        // TARJETA PRINCIPAL: Salas activas con cabecera en 2 filas (nunca se solapa)
        // ============================================================
        tableCard = new UiTheme.RoundedPanel(16, UiTheme.BG_CARD, UiTheme.BORDER_SUBTLE, true);
        tableCard.setLayout(new BorderLayout(10, 10));
        tableCard.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel tableHeader = new JPanel();
        tableHeader.setLayout(new BoxLayout(tableHeader, BoxLayout.Y_AXIS));
        tableHeader.setOpaque(false);

        JPanel titleRow = new JPanel(new BorderLayout(10, 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel titleGroup = new JPanel();
        titleGroup.setLayout(new BoxLayout(titleGroup, BoxLayout.Y_AXIS));
        titleGroup.setOpaque(false);
        JLabel tableTitle = new JLabel("SALAS DISPONIBLES");
        tableTitle.setFont(UiTheme.font(Font.BOLD, 14));
        tableTitle.setForeground(UiTheme.TEXT_PRIMARY);
        JLabel tableSub = new JLabel("Haz doble clic en una sala para unirte o espectar");
        tableSub.setFont(UiTheme.font(Font.PLAIN, 12));
        tableSub.setForeground(UiTheme.TEXT_SECONDARY);
        titleGroup.add(tableTitle);
        titleGroup.add(Box.createVerticalStrut(2));
        titleGroup.add(tableSub);

        UiTheme.ModernButton refreshBtn = UiTheme.createSoftButton("Actualizar", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        refreshBtn.setBorder(new EmptyBorder(6, 12, 6, 12));
        refreshBtn.setFont(UiTheme.font(Font.BOLD, 11));
        refreshBtn.addActionListener(e -> controller.dispatch(controller::refreshRooms));
        JPanel refreshWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        refreshWrap.setOpaque(false);
        refreshWrap.add(refreshBtn);

        titleRow.add(titleGroup, BorderLayout.CENTER);
        titleRow.add(refreshWrap, BorderLayout.EAST);

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        filterBar.setOpaque(false);
        filterBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        filterAllBtn = createFilterPill("Todas", true);
        filterWaitingBtn = createFilterPill("Esperando", false);
        filterLiveBtn = createFilterPill("En curso", false);

        filterAllBtn.addActionListener(e -> setFilter(RoomFilter.ALL));
        filterWaitingBtn.addActionListener(e -> setFilter(RoomFilter.WAITING));
        filterLiveBtn.addActionListener(e -> setFilter(RoomFilter.LIVE));

        filterBar.add(filterAllBtn);
        filterBar.add(filterWaitingBtn);
        filterBar.add(filterLiveBtn);

        tableHeader.add(titleRow);
        tableHeader.add(Box.createVerticalStrut(8));
        tableHeader.add(filterBar);
        tableCard.add(tableHeader, BorderLayout.NORTH);

        String[] columns = {"Código", "Sala", "Blancas", "Negras", "Reloj", "Estado", "Jugadas"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        roomsTable = new JTable(tableModel);
        roomsTable.setRowHeight(42);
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
        applyColumnWidths();

        roomsTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    withSelectedRoom(room -> {
                        boolean asSpectator = room.blackPlayer() != null
                                && !room.isWhite(controller.username())
                                && !room.isBlack(controller.username());
                        controller.dispatch(() -> controller.joinRoom(room.id(), asSpectator));
                    });
                }
            }
        });

        tableScroll = new JScrollPane(roomsTable);
        tableScroll.getViewport().setBackground(UiTheme.BG_CARD);
        tableScroll.setBorder(BorderFactory.createLineBorder(new Color(234, 226, 214), 1, true));
        tableScroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                updateTableResizeMode();
            }
        });
        tableCard.add(tableScroll, BorderLayout.CENTER);

        JPanel tableActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        tableActions.setOpaque(false);

        UiTheme.ModernButton replayBtn = UiTheme.createSoftButton("Ver Replay", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        replayBtn.addActionListener(e -> withSelectedRoom(room ->
                controller.dispatch(() -> controller.openHistoryReplay(room.id()))));

        UiTheme.ModernButton spectateBtn = UiTheme.createSoftButton("Espectar", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        spectateBtn.addActionListener(e -> withSelectedRoom(room ->
                controller.dispatch(() -> controller.joinRoom(room.id(), true))));

        UiTheme.ModernButton joinBtn = UiTheme.createButton("Entrar a jugar", UiTheme.ACCENT_BRAND);
        joinBtn.addActionListener(e -> withSelectedRoom(room ->
                controller.dispatch(() -> controller.joinRoom(room.id(), false))));

        tableActions.add(replayBtn);
        tableActions.add(spectateBtn);
        tableActions.add(joinBtn);
        tableCard.add(tableActions, BorderLayout.SOUTH);

        // ============================================================
        // TARJETAS DE ACCIÓN: "Nueva partida" + "Unirse por código"
        // ============================================================
        rightColumn = new JPanel();
        rightColumn.setLayout(new BoxLayout(rightColumn, BoxLayout.Y_AXIS));
        rightColumn.setOpaque(false);
        rightColumn.setPreferredSize(new Dimension(304, 0));

        // Tarjeta Nueva partida
        newGameCard = new UiTheme.RoundedPanel(16, UiTheme.BG_CARD, UiTheme.BORDER_SUBTLE, true);
        newGameCard.setLayout(new BoxLayout(newGameCard, BoxLayout.Y_AXIS));
        newGameCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        newGameCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel newTitle = new JLabel("NUEVA PARTIDA");
        newTitle.setFont(UiTheme.font(Font.BOLD, 12));
        newTitle.setForeground(UiTheme.TEXT_SECONDARY);
        newTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel clockHint = new JLabel("Control de tiempo");
        clockHint.setFont(UiTheme.font(Font.PLAIN, 12));
        clockHint.setForeground(UiTheme.TEXT_MUTED);
        clockHint.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Rejilla visual de controles de tiempo estilo Chess.com
        JPanel presetGrid = new JPanel(new GridLayout(3, 2, 8, 8));
        presetGrid.setOpaque(false);
        presetGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
        presetGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 122));

        for (int i = 0; i < PRESETS.length; i++) {
            final int idx = i;
            UiTheme.ModernButton btn = UiTheme.createSoftButton(PRESETS[i].label(), UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
            btn.setBorder(new EmptyBorder(8, 8, 8, 8));
            btn.setFont(UiTheme.font(Font.BOLD, 12));
            btn.addActionListener(e -> selectPreset(idx));
            presetButtons[i] = btn;
            presetGrid.add(btn);
        }
        selectPreset(selectedPresetIndex);

        JLabel nameHint = new JLabel("Nombre de la sala (opcional)");
        nameHint.setFont(UiTheme.font(Font.PLAIN, 12));
        nameHint.setForeground(UiTheme.TEXT_MUTED);
        nameHint.setAlignmentX(Component.LEFT_ALIGNMENT);

        roomNameField = UiTheme.createTextField("", "Ej. Partida IS2");
        roomNameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        roomNameField.setAlignmentX(Component.LEFT_ALIGNMENT);

        UiTheme.ModernButton createBtn = UiTheme.createButton("+ Crear partida", UiTheme.ACCENT_BRAND);
        createBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        createBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        createBtn.addActionListener(e -> {
            TimeControlPreset p = PRESETS[selectedPresetIndex];
            controller.dispatch(() -> controller.createRoom(roomNameField.getText(), p.initialSeconds(), p.incrementSeconds()));
        });

        newGameCard.add(newTitle);
        newGameCard.add(Box.createVerticalStrut(10));
        newGameCard.add(clockHint);
        newGameCard.add(Box.createVerticalStrut(6));
        newGameCard.add(presetGrid);
        newGameCard.add(Box.createVerticalStrut(12));
        newGameCard.add(nameHint);
        newGameCard.add(Box.createVerticalStrut(5));
        newGameCard.add(roomNameField);
        newGameCard.add(Box.createVerticalStrut(12));
        newGameCard.add(createBtn);

        // Tarjeta Unirse por código
        joinCodeCard = new UiTheme.RoundedPanel(16, UiTheme.BG_CARD, UiTheme.BORDER_SUBTLE, true);
        joinCodeCard.setLayout(new BoxLayout(joinCodeCard, BoxLayout.Y_AXIS));
        joinCodeCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        joinCodeCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel codeTitle = new JLabel("UNIRSE POR CÓDIGO");
        codeTitle.setFont(UiTheme.font(Font.BOLD, 12));
        codeTitle.setForeground(UiTheme.TEXT_SECONDARY);
        codeTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        codeField = UiTheme.createTextField("", "Código de 6 caracteres (ej. FJ3ETY)");
        codeField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        codeField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel codeButtons = new JPanel(new GridLayout(1, 2, 8, 0));
        codeButtons.setOpaque(false);
        codeButtons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        codeButtons.setAlignmentX(Component.LEFT_ALIGNMENT);

        UiTheme.ModernButton joinCodeBtn = UiTheme.createButton("Jugar", UiTheme.ACCENT_BRAND);
        joinCodeBtn.addActionListener(e ->
                controller.dispatch(() -> controller.joinRoomByCode(codeField.getText(), false)));

        UiTheme.ModernButton spectateCodeBtn = UiTheme.createSoftButton("Espectar", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        spectateCodeBtn.addActionListener(e ->
                controller.dispatch(() -> controller.joinRoomByCode(codeField.getText(), true)));

        codeButtons.add(joinCodeBtn);
        codeButtons.add(spectateCodeBtn);

        joinCodeCard.add(codeTitle);
        joinCodeCard.add(Box.createVerticalStrut(10));
        joinCodeCard.add(codeField);
        joinCodeCard.add(Box.createVerticalStrut(10));
        joinCodeCard.add(codeButtons);

        compactCardsRow = new JPanel(new GridLayout(1, 2, 14, 0));
        compactCardsRow.setOpaque(false);
        compactCardsRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        compactBody = new JPanel();
        compactBody.setLayout(new BoxLayout(compactBody, BoxLayout.Y_AXIS));
        compactBody.setBackground(UiTheme.BG_CANVAS);
        compactBody.setBorder(new EmptyBorder(0, 0, 8, 4));

        compactScroll = new JScrollPane(compactBody,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        compactScroll.setBorder(null);
        compactScroll.getViewport().setBackground(UiTheme.BG_CANVAS);
        compactScroll.getVerticalScrollBar().setUnitIncrement(16);

        applyResponsiveMode(1000);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyResponsiveMode(getWidth());
            }
        });
    }

    private void applyColumnWidths() {
        for (int i = 0; i < COL_WIDTHS.length; i++) {
            roomsTable.getColumnModel().getColumn(i).setPreferredWidth(COL_WIDTHS[i]);
            roomsTable.getColumnModel().getColumn(i).setMinWidth(Math.min(54, COL_WIDTHS[i]));
        }
    }

    private void updateTableResizeMode() {
        int vpWidth = tableScroll.getViewport().getWidth();
        if (vpWidth <= 0) return;
        int desired = vpWidth < MIN_TABLE_WIDTH ? JTable.AUTO_RESIZE_OFF : JTable.AUTO_RESIZE_ALL_COLUMNS;
        if (roomsTable.getAutoResizeMode() != desired) {
            roomsTable.setAutoResizeMode(desired);
            applyColumnWidths();
        }
    }

    private void applyResponsiveMode(int width) {
        if (width <= 0) return;
        int targetMode = width >= 880 ? 0 : (width >= 600 ? 1 : 2);
        if (targetMode == layoutMode) return;
        layoutMode = targetMode;

        removeAll();
        rightColumn.removeAll();
        compactBody.removeAll();
        compactCardsRow.removeAll();

        if (layoutMode == 0) {
            // Modo escritorio ancho: 2 columnas (tabla izquierda + panel derecho)
            tableCard.setPreferredSize(null);
            tableCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
            newGameCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 340));
            joinCodeCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));

            rightColumn.add(newGameCard);
            rightColumn.add(Box.createVerticalStrut(14));
            rightColumn.add(joinCodeCard);
            rightColumn.add(Box.createVerticalGlue());

            add(tableCard, BorderLayout.CENTER);
            add(rightColumn, BorderLayout.EAST);
        } else {
            // Modo compacto / media pantalla: tabla a ancho completo arriba + tarjetas debajo
            tableCard.setAlignmentX(Component.LEFT_ALIGNMENT);
            tableCard.setPreferredSize(new Dimension(0, 310));
            tableCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 360));
            newGameCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
            joinCodeCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

            compactCardsRow.setLayout(layoutMode == 1
                    ? new GridLayout(1, 2, 14, 0)
                    : new GridLayout(2, 1, 0, 12));
            compactCardsRow.add(newGameCard);
            compactCardsRow.add(joinCodeCard);

            compactBody.add(tableCard);
            compactBody.add(Box.createVerticalStrut(14));
            compactBody.add(compactCardsRow);

            add(compactScroll, BorderLayout.CENTER);
        }
        revalidate();
        repaint();
        SwingUtilities.invokeLater(this::updateTableResizeMode);
    }

    private void selectPreset(int index) {
        this.selectedPresetIndex = index;
        for (int i = 0; i < presetButtons.length; i++) {
            boolean active = (i == index);
            presetButtons[i].setButtonColors(
                    active ? UiTheme.ACCENT_BRAND : UiTheme.BG_SUBCARD,
                    active ? Color.WHITE : UiTheme.TEXT_PRIMARY
            );
        }
    }

    private void setFilter(RoomFilter filter) {
        this.currentFilter = filter;
        styleFilterPill(filterAllBtn, filter == RoomFilter.ALL);
        styleFilterPill(filterWaitingBtn, filter == RoomFilter.WAITING);
        styleFilterPill(filterLiveBtn, filter == RoomFilter.LIVE);
        rebuildTable();
    }

    public void updateRooms(List<RoomView> rooms) {
        this.allRooms = rooms != null ? rooms : List.of();
        rebuildTable();
    }

    private void rebuildTable() {
        this.visibleRooms = allRooms.stream().filter(r -> switch (currentFilter) {
            case ALL -> true;
            case WAITING -> "WAITING".equals(r.status());
            case LIVE -> r.isActiveGame();
        }).toList();

        tableModel.setRowCount(0);
        for (RoomView room : this.visibleRooms) {
            String clockLabel = room.hasClock()
                    ? (room.initialTimeSeconds() / 60) + "+" + room.incrementSeconds()
                    : "Sin reloj";
            tableModel.addRow(new Object[]{
                    room.code(),
                    room.name(),
                    room.whitePlayer(),
                    room.blackPlayer() != null ? room.blackPlayer() : "Libre",
                    clockLabel,
                    room.status(),
                    room.moves() != null ? room.moves().size() : 0
            });
        }
    }

    private void withSelectedRoom(java.util.function.Consumer<RoomView> action) {
        int row = roomsTable.getSelectedRow();
        if (row < 0 || row >= visibleRooms.size()) {
            JOptionPane.showMessageDialog(this, "Selecciona una sala de la tabla primero.", "Aviso", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        action.accept(visibleRooms.get(row));
    }

    private UiTheme.ModernButton createFilterPill(String text, boolean active) {
        UiTheme.ModernButton btn = UiTheme.createSoftButton(text,
                active ? UiTheme.ACCENT_BRAND : UiTheme.BG_SUBCARD,
                active ? Color.WHITE : UiTheme.TEXT_SECONDARY);
        btn.setBorder(new EmptyBorder(6, 11, 6, 11));
        btn.setFont(UiTheme.font(Font.BOLD, 11));
        return btn;
    }

    private void styleFilterPill(UiTheme.ModernButton btn, boolean active) {
        btn.setButtonColors(
                active ? UiTheme.ACCENT_BRAND : UiTheme.BG_SUBCARD,
                active ? Color.WHITE : UiTheme.TEXT_SECONDARY
        );
    }

    private static class ModernTableCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            label.setBorder(new EmptyBorder(0, 8, 0, 8));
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
            } else if (column == 3 && "Libre".equals(value)) {
                label.setForeground(UiTheme.TEXT_MUTED);
            } else {
                label.setForeground(UiTheme.TEXT_PRIMARY);
            }
            return label;
        }
    }
}
