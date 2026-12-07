package software.ulpgc.chess.frontend.infrastructure.adapters.ui;

import software.ulpgc.chess.frontend.architecture.model.FrontendModels.RoomView;
import software.ulpgc.chess.frontend.architecture.usecases.ChessClientController;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Panel de Lobby: permite crear salas, unirse por código de invitación,
 * explorar salas disponibles como jugador o espectador y abrir el histórico/replay.
 */
public class LobbyPanel extends JPanel {

    private static final Color BG_DARK = new Color(24, 28, 36);
    private static final Color CARD_BG = new Color(34, 40, 52);
    private static final Color TEXT_LIGHT = new Color(235, 240, 248);
    private static final Color ACCENT = new Color(66, 135, 245);
    private static final Color ACCENT_GREEN = new Color(46, 160, 96);

    private final ChessClientController controller;
    private final JTextField userField;
    private final JTextField roomNameField;
    private final JTextField codeField;
    private final DefaultTableModel tableModel;
    private final JTable roomsTable;
    private List<RoomView> currentRooms = List.of();

    public LobbyPanel(ChessClientController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(16, 16));
        setBackground(BG_DARK);
        setBorder(new EmptyBorder(18, 18, 18, 18));

        // ---- Cabecera de usuario y acciones rápidas ----
        JPanel topGrid = new JPanel(new GridLayout(1, 3, 14, 14));
        topGrid.setOpaque(false);

        // Card 1: Perfil
        JPanel userCard = createCard("1. Tu usuario");
        userField = styledField(controller.username());
        JButton applyUserBtn = styledButton("Aplicar usuario", new Color(80, 90, 110));
        applyUserBtn.addActionListener(e -> {
            controller.setUsername(userField.getText());
            controller.refreshRooms();
        });
        userCard.add(userField, BorderLayout.CENTER);
        userCard.add(applyUserBtn, BorderLayout.SOUTH);

        // Card 2: Crear Sala
        JPanel createCard = createCard("2. Crear nueva sala");
        roomNameField = styledField("Partida IS2");
        JButton createBtn = styledButton("+ Crear Sala", ACCENT_GREEN);
        createBtn.addActionListener(e -> {
            controller.setUsername(userField.getText());
            controller.dispatch(() -> controller.createRoom(roomNameField.getText()));
        });
        createCard.add(roomNameField, BorderLayout.CENTER);
        createCard.add(createBtn, BorderLayout.SOUTH);

        // Card 3: Unirse por código
        JPanel codeCard = createCard("3. Unirse por código (6 caracteres)");
        codeField = styledField("");
        codeField.setToolTipText("Ej: A7K9P2");
        JPanel codeButtons = new JPanel(new GridLayout(1, 2, 8, 0));
        codeButtons.setOpaque(false);
        JButton joinCodeBtn = styledButton("Jugar", ACCENT);
        joinCodeBtn.addActionListener(e -> {
            controller.setUsername(userField.getText());
            controller.dispatch(() -> controller.joinRoomByCode(codeField.getText(), false));
        });
        JButton spectateCodeBtn = styledButton("Espectar", new Color(110, 90, 165));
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
        JPanel tableCard = createCard("Salas disponibles e histórico persistido");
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
        roomsTable.setBackground(new Color(28, 33, 43));
        roomsTable.setForeground(TEXT_LIGHT);
        roomsTable.setGridColor(new Color(52, 60, 74));
        roomsTable.setSelectionBackground(new Color(56, 102, 175));
        roomsTable.setSelectionForeground(Color.WHITE);
        roomsTable.getTableHeader().setBackground(new Color(42, 48, 62));
        roomsTable.getTableHeader().setForeground(TEXT_LIGHT);
        roomsTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        roomsTable.setFont(new Font("SansSerif", Font.PLAIN, 13));

        JScrollPane scroll = new JScrollPane(roomsTable);
        scroll.getViewport().setBackground(new Color(28, 33, 43));
        scroll.setBorder(BorderFactory.createLineBorder(new Color(55, 64, 80)));
        tableCard.add(scroll, BorderLayout.CENTER);

        // Barra inferior de acciones sobre la sala seleccionada
        JPanel actionsBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        actionsBar.setOpaque(false);
        JButton refreshBtn = styledButton("Actualizar lista", new Color(72, 82, 102));
        refreshBtn.addActionListener(e -> controller.dispatch(controller::refreshRooms));

        JButton joinSelectedBtn = styledButton("Entrar a jugar", ACCENT);
        joinSelectedBtn.addActionListener(e -> withSelectedRoom(room -> {
            controller.setUsername(userField.getText());
            controller.dispatch(() -> controller.joinRoom(room.id(), false));
        }));

        JButton spectateSelectedBtn = styledButton("Entrar como espectador", new Color(110, 90, 165));
        spectateSelectedBtn.addActionListener(e -> withSelectedRoom(room -> {
            controller.setUsername(userField.getText());
            controller.dispatch(() -> controller.joinRoom(room.id(), true));
        }));

        JButton replaySelectedBtn = styledButton("Ver Histórico / Replay", new Color(196, 132, 42));
        replaySelectedBtn.addActionListener(e -> withSelectedRoom(room ->
                controller.dispatch(() -> controller.openHistoryReplay(room.id()))));

        actionsBar.add(refreshBtn);
        actionsBar.add(joinSelectedBtn);
        actionsBar.add(spectateSelectedBtn);
        actionsBar.add(replaySelectedBtn);
        tableCard.add(actionsBar, BorderLayout.SOUTH);

        add(tableCard, BorderLayout.CENTER);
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

    private JPanel createCard(String title) {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBackground(CARD_BG);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(55, 64, 80)),
                new EmptyBorder(12, 12, 12, 12)
        ));
        JLabel lbl = new JLabel(title);
        lbl.setForeground(new Color(180, 198, 224));
        lbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        panel.add(lbl, BorderLayout.NORTH);
        return panel;
    }

    private JTextField styledField(String text) {
        JTextField tf = new JTextField(text);
        tf.setBackground(new Color(22, 26, 34));
        tf.setForeground(TEXT_LIGHT);
        tf.setCaretColor(Color.WHITE);
        tf.setFont(new Font("SansSerif", Font.PLAIN, 13));
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(65, 76, 94)),
                new EmptyBorder(6, 8, 6, 8)
        ));
        return tf;
    }

    private JButton styledButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setBorder(new EmptyBorder(8, 12, 8, 12));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }
}
