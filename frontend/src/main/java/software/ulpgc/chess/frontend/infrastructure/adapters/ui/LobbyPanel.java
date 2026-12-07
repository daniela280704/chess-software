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
 * Panel de Lobby adaptable: organiza las tarjetas en 1x3 en pantallas amplias
 * y las apila automáticamente en ventanas estrechas o divididas a media pantalla.
 */
public class LobbyPanel extends JPanel {

    private final ChessClientController controller;
    private final JPanel topGrid;
    private final JTextField userField;
    private final JTextField roomNameField;
    private final JTextField codeField;
    private final DefaultTableModel tableModel;
    private final JTable roomsTable;
    private List<RoomView> currentRooms = List.of();
    private boolean compactMode = false;

    public LobbyPanel(ChessClientController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(12, 12));
        setBackground(UiTheme.BG_CANVAS);
        setBorder(new EmptyBorder(14, 14, 14, 14));

        // ---- Cabecera de usuario y acciones rápidas (adaptable 1x3 <-> 3x1) ----
        topGrid = new JPanel(new GridLayout(1, 3, 12, 12));
        topGrid.setOpaque(false);

        // Card 1: Perfil
        JPanel userCard = UiTheme.createCard("1. Tu usuario");
        userField = UiTheme.createTextField(controller.username());
        JButton applyUserBtn = UiTheme.createButton("Aplicar usuario", UiTheme.ACCENT_SLATE);
        applyUserBtn.addActionListener(e -> {
            controller.setUsername(userField.getText());
            controller.refreshRooms();
        });
        userCard.add(userField, BorderLayout.CENTER);
        userCard.add(applyUserBtn, BorderLayout.SOUTH);

        // Card 2: Crear Sala
        JPanel createCard = UiTheme.createCard("2. Crear nueva sala");
        roomNameField = UiTheme.createTextField("Partida IS2");
        JButton createBtn = UiTheme.createButton("+ Crear Sala", UiTheme.ACCENT_EMERALD);
        createBtn.addActionListener(e -> {
            controller.setUsername(userField.getText());
            controller.dispatch(() -> controller.createRoom(roomNameField.getText()));
        });
        createCard.add(roomNameField, BorderLayout.CENTER);
        createCard.add(createBtn, BorderLayout.SOUTH);

        // Card 3: Unirse por código
        JPanel codeCard = UiTheme.createCard("3. Unirse por código (6 caracteres)");
        codeField = UiTheme.createTextField("");
        codeField.setToolTipText("Ej: A7K9P2");
        JPanel codeButtons = new JPanel(new GridLayout(1, 2, 8, 0));
        codeButtons.setOpaque(false);
        JButton joinCodeBtn = UiTheme.createButton("Jugar", UiTheme.ACCENT_INDIGO);
        joinCodeBtn.addActionListener(e -> {
            controller.setUsername(userField.getText());
            controller.dispatch(() -> controller.joinRoomByCode(codeField.getText(), false));
        });
        JButton spectateCodeBtn = UiTheme.createButton("Espectar", UiTheme.ACCENT_VIOLET);
        spectateCodeBtn.addActionListener(e -> {
            controller.setUsername(userField.getText());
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

        // ---- Tabla central de salas disponibles ----
        JPanel tableCard = UiTheme.createCard("Salas disponibles e histórico persistido");
        String[] columns = {"Código", "Sala", "Blancas", "Negras", "Estado", "Jugadas", "Ganador"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        roomsTable = new JTable(tableModel);
        roomsTable.setRowHeight(30);
        roomsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        roomsTable.setBackground(UiTheme.BG_SUBCARD);
        roomsTable.setForeground(UiTheme.TEXT_PRIMARY);
        roomsTable.setGridColor(UiTheme.BORDER_SUBTLE);
        roomsTable.setSelectionBackground(UiTheme.TABLE_SELECT_BG);
        roomsTable.setSelectionForeground(UiTheme.TEXT_PRIMARY);
        roomsTable.setFillsViewportHeight(true);
        roomsTable.setFont(new Font("SansSerif", Font.PLAIN, 13));
        roomsTable.getTableHeader().setBackground(UiTheme.BG_HEADER);
        roomsTable.getTableHeader().setForeground(UiTheme.TEXT_PRIMARY);
        roomsTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        roomsTable.setDefaultRenderer(Object.class, new AlternatingRowRenderer());

        JScrollPane scroll = new JScrollPane(roomsTable);
        scroll.getViewport().setBackground(UiTheme.BG_SUBCARD);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER_SUBTLE));
        tableCard.add(scroll, BorderLayout.CENTER);

        // Barra inferior adaptable con WrapLayout
        JPanel actionsBar = new JPanel(new UiTheme.WrapLayout(FlowLayout.RIGHT, 8, 6));
        actionsBar.setOpaque(false);
        JButton refreshBtn = UiTheme.createButton("Actualizar lista", UiTheme.ACCENT_SLATE);
        refreshBtn.addActionListener(e -> controller.dispatch(controller::refreshRooms));

        JButton joinSelectedBtn = UiTheme.createButton("Entrar a jugar", UiTheme.ACCENT_INDIGO);
        joinSelectedBtn.addActionListener(e -> withSelectedRoom(room -> {
            controller.setUsername(userField.getText());
            controller.dispatch(() -> controller.joinRoom(room.id(), false));
        }));

        JButton spectateSelectedBtn = UiTheme.createButton("Espectar", UiTheme.ACCENT_VIOLET);
        spectateSelectedBtn.addActionListener(e -> withSelectedRoom(room -> {
            controller.setUsername(userField.getText());
            controller.dispatch(() -> controller.joinRoom(room.id(), true));
        }));

        JButton replaySelectedBtn = UiTheme.createButton("Ver Histórico / Replay", UiTheme.ACCENT_AMBER);
        replaySelectedBtn.addActionListener(e -> withSelectedRoom(room ->
                controller.dispatch(() -> controller.openHistoryReplay(room.id()))));

        actionsBar.add(refreshBtn);
        actionsBar.add(joinSelectedBtn);
        actionsBar.add(spectateSelectedBtn);
        actionsBar.add(replaySelectedBtn);
        tableCard.add(actionsBar, BorderLayout.SOUTH);

        add(tableCard, BorderLayout.CENTER);

        // Adaptación automática según ancho disponible
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                boolean shouldBeCompact = getWidth() > 0 && getWidth() < 760;
                if (shouldBeCompact != compactMode) {
                    compactMode = shouldBeCompact;
                    topGrid.setLayout(compactMode
                            ? new GridLayout(3, 1, 8, 8)
                            : new GridLayout(1, 3, 12, 12));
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
            tableModel.addRow(new Object[]{
                    room.code(),
                    room.name(),
                    room.whitePlayer(),
                    room.blackPlayer() != null ? room.blackPlayer() : "(esperando...)",
                    room.status(),
                    room.moves() != null ? room.moves().size() : 0,
                    room.winner() != null ? room.winner() : "-"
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

    private static class AlternatingRowRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (!isSelected) {
                c.setBackground(row % 2 == 0 ? UiTheme.BG_CARD : UiTheme.BG_ALT_ROW);
                c.setForeground(column == 0 ? UiTheme.ACCENT_CODE_TEXT : UiTheme.TEXT_PRIMARY);
            } else {
                c.setBackground(UiTheme.TABLE_SELECT_BG);
                c.setForeground(UiTheme.TEXT_PRIMARY);
            }
            if (c instanceof JComponent jc) {
                jc.setBorder(new EmptyBorder(0, 8, 0, 8));
            }
            return c;
        }
    }
}
