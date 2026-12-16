package software.ulpgc.chess.frontend.infrastructure.adapters.ui;

import software.ulpgc.chess.frontend.architecture.model.FrontendModels.*;
import software.ulpgc.chess.frontend.architecture.usecases.ChessClientController;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * Panel lateral de Partida estilo Chess.com:
 * - Cabecera con nombre de sala, código copiable y estado de partida.
 * - Tabla de notación en 2 columnas (# | Blancas | Negras) navegable con un clic.
 * - Controles de Replay integrados (|< < > >| + Volver a directo).
 * - Acciones de partida (Ofrecer/Aceptar tablas, Rendirse y Sincronizar).
 */
public class HistoryReplayPanel extends UiTheme.RoundedPanel {

    private final ChessClientController controller;
    private final JLabel roomNameLabel;
    private final JLabel roomCodeLabel;
    private final UiTheme.ModernButton copyCodeBtn;
    private final UiTheme.PillBadge statusBadge;
    private final UiTheme.RoundedPanel resultBanner;
    private final JLabel resultTitleLabel;
    private final JLabel resultDetailLabel;
    private final JLabel replayStateLabel;
    private final DefaultTableModel movesModel;
    private final JTable movesTable;
    private final UiTheme.ModernButton btnFirst;
    private final UiTheme.ModernButton btnPrev;
    private final UiTheme.ModernButton btnNext;
    private final UiTheme.ModernButton btnLast;
    private final UiTheme.ModernButton btnBackLive;

    private final UiTheme.ModernButton offerDrawBtn;
    private final UiTheme.ModernButton acceptDrawBtn;
    private final UiTheme.ModernButton declineDrawBtn;
    private final UiTheme.ModernButton resignBtn;
    private final UiTheme.ModernButton syncBtn;

    private String currentRoomCode;
    private int totalPlies = 0;
    private int highlightedPly = -1;

    public HistoryReplayPanel(ChessClientController controller) {
        super(16, UiTheme.BG_CARD, UiTheme.BORDER_SUBTLE, true);
        this.controller = controller;
        setLayout(new BorderLayout(8, 10));
        setMinimumSize(new Dimension(260, 220));
        setBorder(new EmptyBorder(14, 14, 14, 14));

        // ---- Cabecera: Sala + Código copiable + Insignia de estado ----
        JPanel topHeader = new JPanel();
        topHeader.setLayout(new BoxLayout(topHeader, BoxLayout.Y_AXIS));
        topHeader.setOpaque(false);

        JPanel titleRow = new JPanel(new BorderLayout(6, 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        roomNameLabel = new JLabel("Sin sala activa");
        roomNameLabel.setFont(UiTheme.font(Font.BOLD, 14));
        roomNameLabel.setForeground(UiTheme.TEXT_PRIMARY);

        statusBadge = UiTheme.createBadge(" ", UiTheme.BADGE_TURN_BG, UiTheme.BADGE_TURN_FG);
        statusBadge.setVisible(false);

        titleRow.add(roomNameLabel, BorderLayout.CENTER);
        titleRow.add(statusBadge, BorderLayout.EAST);

        JPanel codeRow = new JPanel(new BorderLayout(6, 0));
        codeRow.setOpaque(false);
        codeRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        roomCodeLabel = new JLabel("Crea o únete a una sala desde Jugar");
        roomCodeLabel.setFont(UiTheme.font(Font.PLAIN, 12));
        roomCodeLabel.setForeground(UiTheme.TEXT_SECONDARY);

        copyCodeBtn = UiTheme.createSoftButton("Copiar código", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        copyCodeBtn.setBorder(new EmptyBorder(4, 10, 4, 10));
        copyCodeBtn.setFont(UiTheme.font(Font.BOLD, 11));
        copyCodeBtn.setVisible(false);
        copyCodeBtn.addActionListener(e -> copyRoomCode());

        codeRow.add(roomCodeLabel, BorderLayout.CENTER);
        codeRow.add(copyCodeBtn, BorderLayout.EAST);

        resultBanner = new UiTheme.RoundedPanel(10, UiTheme.BADGE_TURN_BG, UiTheme.ACCENT_BRAND, false);
        resultBanner.setLayout(new BoxLayout(resultBanner, BoxLayout.Y_AXIS));
        resultBanner.setBorder(new EmptyBorder(8, 12, 8, 12));
        resultBanner.setAlignmentX(Component.LEFT_ALIGNMENT);
        resultBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));

        resultTitleLabel = new JLabel("");
        resultTitleLabel.setFont(UiTheme.font(Font.BOLD, 13));
        resultTitleLabel.setForeground(UiTheme.ACCENT_BRAND);
        resultTitleLabel.setIconTextGap(7);
        resultTitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        resultDetailLabel = new JLabel("");
        resultDetailLabel.setFont(UiTheme.font(Font.PLAIN, 11));
        resultDetailLabel.setForeground(UiTheme.TEXT_SECONDARY);
        resultDetailLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        resultBanner.add(resultTitleLabel);
        resultBanner.add(Box.createVerticalStrut(2));
        resultBanner.add(resultDetailLabel);
        resultBanner.setVisible(false);

        topHeader.add(titleRow);
        topHeader.add(Box.createVerticalStrut(4));
        topHeader.add(codeRow);
        topHeader.add(Box.createVerticalStrut(8));
        topHeader.add(resultBanner);
        add(topHeader, BorderLayout.NORTH);

        // ---- Tabla de movimientos en 2 columnas estilo Chess.com (# | Blancas | Negras) ----
        String[] cols = {"#", "Blancas", "Negras"};
        movesModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        movesTable = new JTable(movesModel);
        movesTable.setRowHeight(26);
        movesTable.setBackground(UiTheme.BG_SUBCARD);
        movesTable.setForeground(UiTheme.TEXT_PRIMARY);
        movesTable.setFont(new Font("Consolas", Font.PLAIN, 12));
        movesTable.setShowVerticalLines(false);
        movesTable.setShowHorizontalLines(true);
        movesTable.setGridColor(new Color(238, 231, 220));
        movesTable.setRowSelectionAllowed(false);
        movesTable.setCellSelectionEnabled(false);
        movesTable.setFillsViewportHeight(true);
        movesTable.getColumnModel().getColumn(0).setMinWidth(44);
        movesTable.getColumnModel().getColumn(0).setPreferredWidth(46);
        movesTable.getColumnModel().getColumn(0).setMaxWidth(54);
        movesTable.getTableHeader().setBackground(UiTheme.BG_CARD);
        movesTable.getTableHeader().setForeground(UiTheme.TEXT_SECONDARY);
        movesTable.getTableHeader().setFont(UiTheme.font(Font.BOLD, 11));
        movesTable.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER_SUBTLE));
        movesTable.setDefaultRenderer(Object.class, new MoveCellRenderer());

        movesTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = movesTable.rowAtPoint(e.getPoint());
                int col = movesTable.columnAtPoint(e.getPoint());
                if (row >= 0 && (col == 1 || col == 2)) {
                    int ply = row * 2 + col;
                    if (ply <= totalPlies) {
                        controller.dispatch(() -> controller.jumpToReplayStep(ply));
                    }
                }
            }
        });

        JScrollPane scroll = new JScrollPane(movesTable);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(234, 226, 214), 1, true));
        scroll.getViewport().setBackground(UiTheme.BG_SUBCARD);
        add(scroll, BorderLayout.CENTER);

        // ---- Bloque inferior: Replay integrado + Acciones de partida ----
        JPanel bottomStack = new JPanel();
        bottomStack.setLayout(new BoxLayout(bottomStack, BoxLayout.Y_AXIS));
        bottomStack.setOpaque(false);

        JPanel replayHeaderRow = new JPanel(new BorderLayout(6, 0));
        replayHeaderRow.setOpaque(false);
        replayHeaderRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        replayStateLabel = new JLabel("Sin jugadas");
        replayStateLabel.setFont(UiTheme.font(Font.BOLD, 11));
        replayStateLabel.setForeground(UiTheme.TEXT_SECONDARY);

        btnBackLive = UiTheme.createButton("Volver a directo", UiTheme.ACCENT_BRAND);
        btnBackLive.setBorder(new EmptyBorder(4, 10, 4, 10));
        btnBackLive.setFont(UiTheme.font(Font.BOLD, 11));
        btnBackLive.setVisible(false);
        btnBackLive.addActionListener(e -> controller.dispatch(controller::exitReplay));

        replayHeaderRow.add(replayStateLabel, BorderLayout.CENTER);
        replayHeaderRow.add(btnBackLive, BorderLayout.EAST);

        JPanel navButtons = new JPanel(new GridLayout(1, 4, 6, 0));
        navButtons.setOpaque(false);
        navButtons.setAlignmentX(Component.LEFT_ALIGNMENT);
        navButtons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));

        btnFirst = UiTheme.createSoftButton("|<", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        btnPrev = UiTheme.createSoftButton("<", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        btnNext = UiTheme.createSoftButton(">", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        btnLast = UiTheme.createSoftButton(">|", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);

        btnFirst.addActionListener(e -> controller.dispatch(controller::replayFirst));
        btnPrev.addActionListener(e -> controller.dispatch(controller::replayPrev));
        btnNext.addActionListener(e -> controller.dispatch(controller::replayNext));
        btnLast.addActionListener(e -> {
            if (controller.isReplayMode()) {
                controller.dispatch(controller::replayLast);
            }
        });

        navButtons.add(btnFirst);
        navButtons.add(btnPrev);
        navButtons.add(btnNext);
        navButtons.add(btnLast);

        // Separador fino antes de las acciones de partida
        JSeparator sep = new JSeparator();
        sep.setForeground(UiTheme.BORDER_SUBTLE);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 2));

        // Acciones de partida (Tablas / Rendirse / Sincronizar)
        JPanel drawResponseRow = new JPanel(new GridLayout(1, 2, 6, 0));
        drawResponseRow.setOpaque(false);
        drawResponseRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        drawResponseRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));

        acceptDrawBtn = UiTheme.createButton("Aceptar tablas", UiTheme.ACCENT_EMERALD);
        acceptDrawBtn.setVisible(false);
        acceptDrawBtn.addActionListener(e -> controller.dispatch(() -> controller.respondDraw(true)));

        declineDrawBtn = UiTheme.createSoftButton("Rechazar", UiTheme.BG_SUBCARD, UiTheme.TEXT_SECONDARY);
        declineDrawBtn.setVisible(false);
        declineDrawBtn.addActionListener(e -> controller.dispatch(() -> controller.respondDraw(false)));

        drawResponseRow.add(acceptDrawBtn);
        drawResponseRow.add(declineDrawBtn);

        JPanel gameActions = new JPanel(new GridLayout(1, 3, 6, 0));
        gameActions.setOpaque(false);
        gameActions.setAlignmentX(Component.LEFT_ALIGNMENT);
        gameActions.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

        offerDrawBtn = UiTheme.createSoftButton("Tablas", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        offerDrawBtn.setBorder(new EmptyBorder(6, 4, 6, 4));
        offerDrawBtn.setFont(UiTheme.font(Font.BOLD, 11));
        offerDrawBtn.setEnabled(false);
        offerDrawBtn.addActionListener(e -> controller.dispatch(controller::offerDraw));

        resignBtn = UiTheme.createSoftButton("Rendirse", new Color(252, 236, 238), UiTheme.ACCENT_ROSE);
        resignBtn.setBorder(new EmptyBorder(6, 4, 6, 4));
        resignBtn.setFont(UiTheme.font(Font.BOLD, 11));
        resignBtn.setEnabled(false);
        resignBtn.addActionListener(e -> controller.dispatch(controller::resign));

        syncBtn = UiTheme.createSoftButton("Sincronizar", UiTheme.BG_SUBCARD, UiTheme.TEXT_SECONDARY);
        syncBtn.setBorder(new EmptyBorder(6, 4, 6, 4));
        syncBtn.setFont(UiTheme.font(Font.BOLD, 11));
        syncBtn.setEnabled(false);
        syncBtn.addActionListener(e -> controller.dispatch(controller::refreshActiveRoom));

        gameActions.add(offerDrawBtn);
        gameActions.add(resignBtn);
        gameActions.add(syncBtn);

        bottomStack.add(replayHeaderRow);
        bottomStack.add(Box.createVerticalStrut(6));
        bottomStack.add(navButtons);
        bottomStack.add(Box.createVerticalStrut(10));
        bottomStack.add(sep);
        bottomStack.add(Box.createVerticalStrut(8));
        bottomStack.add(drawResponseRow);
        bottomStack.add(Box.createVerticalStrut(4));
        bottomStack.add(gameActions);
        add(bottomStack, BorderLayout.SOUTH);

        updateReplayButtons(false, false);
    }

    public void updateLiveRoom(RoomView room) {
        if (room == null) {
            this.currentRoomCode = null;
            this.totalPlies = 0;
            this.highlightedPly = -1;
            roomNameLabel.setText("Sin sala activa");
            roomCodeLabel.setText("Crea o únete a una sala desde Jugar");
            copyCodeBtn.setVisible(false);
            statusBadge.setVisible(false);
            resultBanner.setVisible(false);
            movesModel.setRowCount(0);
            replayStateLabel.setText("Sin jugadas");
            btnBackLive.setVisible(false);
            offerDrawBtn.setEnabled(false);
            resignBtn.setEnabled(false);
            syncBtn.setEnabled(false);
            acceptDrawBtn.setVisible(false);
            declineDrawBtn.setVisible(false);
            updateReplayButtons(false, false);
            return;
        }

        this.currentRoomCode = room.code();
        roomNameLabel.setText(room.name());
        roomCodeLabel.setText("Código: " + room.code());
        copyCodeBtn.setVisible(true);
        updateStatusBadge(room, false);
        updateResultBanner(room);

        List<MoveView> moves = room.moves() != null ? room.moves() : List.of();
        this.totalPlies = moves.size();
        this.highlightedPly = totalPlies > 0 ? totalPlies : -1;
        populateTwoColumnMoves(moves);
        scrollToLatestMove();

        replayStateLabel.setText(totalPlies == 0
                ? "En directo • Sin jugadas aún"
                : "En directo • " + totalPlies + " jugadas");
        btnBackLive.setVisible(false);

        updateGameActionButtons(room);
        updateReplayButtons(totalPlies > 0, false);
        movesTable.repaint();
    }

    public void updateReplay(HistoryView history, int stepIndex, boolean active) {
        if (!active || history == null) {
            updateLiveRoom(controller.activeRoom());
            return;
        }
        this.currentRoomCode = history.roomCode();
        roomNameLabel.setText(history.roomName());
        roomCodeLabel.setText("Código: " + history.roomCode());
        copyCodeBtn.setVisible(true);

        statusBadge.setText("MODO REPLAY");
        statusBadge.setPillStyle(UiTheme.ACCENT_BRAND, Color.WHITE);
        statusBadge.setVisible(true);

        List<MoveView> moves = history.steps().stream()
                .filter(s -> s.ply() > 0 && s.move() != null)
                .map(ReplayStepView::move)
                .toList();
        this.totalPlies = moves.size();
        int safe = Math.max(0, Math.min(stepIndex, totalPlies));
        this.highlightedPly = safe;
        populateTwoColumnMoves(moves);

        if (safe > 0) {
            int row = (safe - 1) / 2;
            if (row < movesTable.getRowCount()) {
                movesTable.scrollRectToVisible(movesTable.getCellRect(row, 0, true));
            }
        }

        replayStateLabel.setText("REPLAY • Jugada " + safe + " de " + totalPlies);
        btnBackLive.setVisible(true);

        if (controller.activeRoom() != null) {
            updateGameActionButtons(controller.activeRoom());
            updateResultBanner(controller.activeRoom());
        } else {
            resultBanner.setVisible(false);
        }
        updateReplayButtons(totalPlies > 0, true);
        movesTable.repaint();
    }

    private void populateTwoColumnMoves(List<MoveView> moves) {
        movesModel.setRowCount(0);
        for (int i = 0; i < moves.size(); i += 2) {
            int moveNumber = (i / 2) + 1;
            String whiteMove = moves.get(i).notation();
            String blackMove = (i + 1 < moves.size()) ? moves.get(i + 1).notation() : "";
            movesModel.addRow(new Object[]{moveNumber + ".", whiteMove, blackMove});
        }
        if (movesTable.getRowCount() > 0 && !controller.isReplayMode()) {
            int lastRow = movesTable.getRowCount() - 1;
            movesTable.scrollRectToVisible(movesTable.getCellRect(lastRow, 0, true));
        }
    }

    private void updateStatusBadge(RoomView room, boolean replay) {
        if (replay) {
            statusBadge.setText("MODO REPLAY");
            statusBadge.setPillStyle(UiTheme.ACCENT_BRAND, Color.WHITE);
            statusBadge.setVisible(true);
            return;
        }
        String text = switch (room.status()) {
            case "WAITING" -> "Esperando";
            case "CHECK" -> "JAQUE";
            case "CHECKMATE" -> "JAQUE MATE";
            case "STALEMATE" -> "AHOGADO";
            case "DRAW" -> "TABLAS";
            case "RESIGNED" -> "RENDICIÓN";
            case "TIMEOUT" -> "TIEMPO";
            case "ABANDONED" -> "ABANDONO";
            default -> "White".equalsIgnoreCase(room.turn()) ? "Turno Blancas" : "Turno Negras";
        };
        Color bg = switch (room.status()) {
            case "CHECK", "CHECKMATE", "TIMEOUT", "ABANDONED" -> UiTheme.ACCENT_ROSE;
            case "WAITING", "STALEMATE", "DRAW", "RESIGNED" -> UiTheme.ACCENT_SLATE;
            default -> UiTheme.BADGE_TURN_BG;
        };
        Color fg = (bg == UiTheme.BADGE_TURN_BG) ? UiTheme.BADGE_TURN_FG : Color.WHITE;
        statusBadge.setText(text);
        statusBadge.setPillStyle(bg, fg);
        statusBadge.setVisible(true);
    }

    private void updateResultBanner(RoomView room) {
        if (room == null || room.isActiveGame() || "WAITING".equals(room.status())) {
            resultBanner.setVisible(false);
            return;
        }
        String reason = describeFinishReason(room);
        if (room.winner() != null && !room.winner().isBlank()) {
            boolean iWon = room.winner().equalsIgnoreCase(controller.username());
            resultTitleLabel.setIcon(UiTheme.createCrownIcon(UiTheme.ACCENT_BRAND, 16));
            resultTitleLabel.setText(iWon
                    ? "¡Has ganado! (" + room.winner() + ")"
                    : "Victoria de " + room.winner());
            resultDetailLabel.setText(reason);
        } else {
            resultTitleLabel.setIcon(null);
            resultTitleLabel.setText("STALEMATE".equals(room.status()) ? "◆ Empate por ahogado" : "═ Partida en tablas");
            resultDetailLabel.setText(reason);
        }
        resultBanner.setVisible(true);
    }

    private void scrollToLatestMove() {
        int lastRow = movesTable.getRowCount() - 1;
        if (lastRow >= 0) {
            SwingUtilities.invokeLater(() -> {
                if (lastRow < movesTable.getRowCount()) {
                    movesTable.scrollRectToVisible(movesTable.getCellRect(lastRow, 0, true));
                }
            });
        }
    }

    public static String describeFinishReason(RoomView room) {
        if (room == null) return "";
        if (room.resultReason() != null && !room.resultReason().isBlank()) {
            return room.resultReason();
        }
        return switch (room.status()) {
            case "CHECKMATE" -> "Por jaque mate";
            case "RESIGNED" -> "Por rendición";
            case "TIMEOUT" -> "Por tiempo agotado";
            case "ABANDONED" -> "Por abandono del rival";
            case "STALEMATE" -> "Rey ahogado — sin jugadas legales";
            case "DRAW" -> "Tablas acordadas";
            default -> room.status();
        };
    }

    private void updateGameActionButtons(RoomView room) {
        boolean isActivePlayer = !room.isSpectator(controller.username()) && room.isActiveGame();
        syncBtn.setEnabled(true);
        resignBtn.setEnabled(isActivePlayer);

        boolean pendingForMe = isActivePlayer && room.hasPendingDrawOfferFor(controller.username());
        boolean offeredByMe = isActivePlayer && room.hasDrawOfferedBy(controller.username());
        acceptDrawBtn.setVisible(pendingForMe);
        declineDrawBtn.setVisible(pendingForMe);
        offerDrawBtn.setEnabled(isActivePlayer && !offeredByMe && !pendingForMe);
        offerDrawBtn.setText(offeredByMe ? "Ofrecidas" : "Tablas");
    }

    private void updateReplayButtons(boolean hasMoves, boolean inReplay) {
        btnFirst.setEnabled(hasMoves);
        btnPrev.setEnabled(hasMoves);
        btnNext.setEnabled(hasMoves && inReplay);
        btnLast.setEnabled(hasMoves && inReplay);
    }

    private void copyRoomCode() {
        if (currentRoomCode == null || currentRoomCode.isBlank()) return;
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(currentRoomCode), null);
            copyCodeBtn.setText("¡Copiado!");
            Timer reset = new Timer(1500, e -> copyCodeBtn.setText("Copiar código"));
            reset.setRepeats(false);
            reset.start();
        } catch (Exception ignored) {
        }
    }

    private class MoveCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, false, false, row, column);
            label.setBorder(column == 0 ? new EmptyBorder(0, 4, 0, 6) : new EmptyBorder(0, 8, 0, 8));
            label.setHorizontalAlignment(column == 0 ? SwingConstants.RIGHT : SwingConstants.LEFT);
            int cellPly = (column == 1 || column == 2) ? (row * 2 + column) : -1;
            boolean isCurrent = cellPly > 0 && cellPly == highlightedPly;

            if (isCurrent) {
                label.setBackground(UiTheme.ACCENT_BRAND);
                label.setForeground(Color.WHITE);
                label.setFont(new Font("Consolas", Font.BOLD, 12));
            } else {
                label.setBackground(row % 2 == 0 ? UiTheme.BG_SUBCARD : UiTheme.BG_CARD);
                label.setForeground(column == 0 ? UiTheme.TEXT_MUTED : UiTheme.TEXT_PRIMARY);
                label.setFont(new Font("Consolas", column == 0 ? Font.PLAIN : Font.BOLD, 12));
            }
            return label;
        }
    }
}
