package software.ulpgc.chess.frontend.infrastructure.adapters.ui;

import software.ulpgc.chess.frontend.architecture.model.FrontendModels.*;
import software.ulpgc.chess.frontend.architecture.usecases.ChessClientController;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * Panel lateral moderno de Histórico, Modo Replay paso a paso
 * y Evaluador de Balance Material / Piezas Capturadas.
 */
public class HistoryReplayPanel extends UiTheme.RoundedPanel {

    private final ChessClientController controller;
    private final JLabel materialSummaryLabel;
    private final JLabel capturedWhiteLabel;
    private final JLabel capturedBlackLabel;
    private final JLabel replayStepLabel;
    private final DefaultListModel<String> moveListModel;
    private final JList<String> moveList;
    private final UiTheme.ModernButton btnFirst;
    private final UiTheme.ModernButton btnPrev;
    private final UiTheme.ModernButton btnNext;
    private final UiTheme.ModernButton btnLast;
    private final UiTheme.ModernButton btnToggleReplay;

    private boolean updatingList = false;

    public HistoryReplayPanel(ChessClientController controller) {
        super(16, UiTheme.BG_CARD, UiTheme.BORDER_SUBTLE, true);
        this.controller = controller;
        setLayout(new BorderLayout(8, 10));
        setMinimumSize(new Dimension(200, 160));
        setBorder(new EmptyBorder(14, 14, 14, 14));

        // ---- Tarjeta interior de balance material ----
        UiTheme.RoundedPanel materialBox = new UiTheme.RoundedPanel(12, UiTheme.BG_SUBCARD, new Color(234, 226, 212), false);
        materialBox.setLayout(new GridLayout(3, 1, 2, 3));
        materialBox.setBorder(new EmptyBorder(9, 12, 9, 12));

        materialSummaryLabel = new JLabel("Balance material: Igualado (0)");
        materialSummaryLabel.setForeground(UiTheme.STATUS_OK);
        materialSummaryLabel.setFont(UiTheme.font(Font.BOLD, 12));

        capturedWhiteLabel = new JLabel("Capturadas por Blancas: —");
        capturedWhiteLabel.setForeground(UiTheme.TEXT_PRIMARY);
        capturedWhiteLabel.setFont(UiTheme.symbolFont(13));

        capturedBlackLabel = new JLabel("Capturadas por Negras: —");
        capturedBlackLabel.setForeground(UiTheme.TEXT_PRIMARY);
        capturedBlackLabel.setFont(UiTheme.symbolFont(13));

        materialBox.add(materialSummaryLabel);
        materialBox.add(capturedWhiteLabel);
        materialBox.add(capturedBlackLabel);
        add(materialBox, BorderLayout.NORTH);

        // ---- Sección central de histórico ----
        JPanel historySection = new JPanel(new BorderLayout(0, 6));
        historySection.setOpaque(false);

        JLabel historyTitle = new JLabel("HISTÓRICO DE MOVIMIENTOS");
        historyTitle.setForeground(UiTheme.TEXT_SECONDARY);
        historyTitle.setFont(UiTheme.font(Font.BOLD, 11));
        historySection.add(historyTitle, BorderLayout.NORTH);

        moveListModel = new DefaultListModel<>();
        moveList = new JList<>(moveListModel);
        moveList.setBackground(UiTheme.BG_SUBCARD);
        moveList.setForeground(UiTheme.TEXT_PRIMARY);
        moveList.setFont(new Font("Consolas", Font.PLAIN, 12));
        moveList.setFixedCellHeight(24);
        moveList.setSelectionBackground(UiTheme.ACCENT_BRAND);
        moveList.setSelectionForeground(Color.WHITE);
        moveList.setBorder(new EmptyBorder(4, 6, 4, 6));
        moveList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !updatingList && controller.isReplayMode()) {
                int idx = moveList.getSelectedIndex();
                if (idx >= 0) {
                    controller.setReplayIndex(idx);
                }
            }
        });

        JScrollPane scroll = new JScrollPane(moveList);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(234, 226, 214), 1, true));
        scroll.getViewport().setBackground(UiTheme.BG_SUBCARD);
        historySection.add(scroll, BorderLayout.CENTER);
        add(historySection, BorderLayout.CENTER);

        // ---- Controles de Replay ----
        JPanel replayControls = new JPanel(new BorderLayout(6, 8));
        replayControls.setOpaque(false);

        replayStepLabel = new JLabel("En directo", SwingConstants.CENTER);
        replayStepLabel.setForeground(UiTheme.TEXT_SECONDARY);
        replayStepLabel.setFont(UiTheme.font(Font.BOLD, 12));

        JPanel navButtons = new JPanel(new GridLayout(1, 4, 6, 0));
        navButtons.setOpaque(false);
        btnFirst = UiTheme.createSoftButton("|<", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        btnPrev = UiTheme.createSoftButton("<", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        btnNext = UiTheme.createSoftButton(">", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        btnLast = UiTheme.createSoftButton(">|", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);

        btnFirst.addActionListener(e -> controller.replayFirst());
        btnPrev.addActionListener(e -> controller.replayPrev());
        btnNext.addActionListener(e -> controller.replayNext());
        btnLast.addActionListener(e -> controller.replayLast());

        navButtons.add(btnFirst);
        navButtons.add(btnPrev);
        navButtons.add(btnNext);
        navButtons.add(btnLast);

        btnToggleReplay = UiTheme.createSoftButton("Abrir Replay / Histórico", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        btnToggleReplay.addActionListener(e -> {
            if (controller.isReplayMode()) {
                controller.exitReplay();
            } else {
                controller.openHistoryReplay(null);
            }
        });

        replayControls.add(replayStepLabel, BorderLayout.NORTH);
        replayControls.add(navButtons, BorderLayout.CENTER);
        replayControls.add(btnToggleReplay, BorderLayout.SOUTH);
        add(replayControls, BorderLayout.SOUTH);

        setReplayButtonsEnabled(false);
    }

    public void updateLiveRoom(RoomView room) {
        if (room == null) {
            moveListModel.clear();
            materialSummaryLabel.setText("Balance material: —");
            capturedWhiteLabel.setText("Capturadas por Blancas: —");
            capturedBlackLabel.setText("Capturadas por Negras: —");
            replayStepLabel.setText("Sin sala activa");
            setReplayButtonsEnabled(false);
            return;
        }
        updateMaterial(room.material());
        updatingList = true;
        moveListModel.clear();
        List<MoveView> moves = room.moves();
        if (moves != null) {
            for (MoveView m : moves) {
                String sideTag = (m.number() % 2 == 1) ? "B" : "N";
                moveListModel.addElement(String.format("%2d. [%s] %-9s (%s)", m.number(), sideTag, m.notation(), m.player()));
            }
        }
        updatingList = false;
        replayStepLabel.setText("En directo  •  " + (moves == null ? 0 : moves.size()) + " jugadas");
        btnToggleReplay.setText("Abrir Replay / Histórico");
        btnToggleReplay.setButtonColors(UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        setReplayButtonsEnabled(false);
    }

    public void updateReplay(HistoryView history, int stepIndex, boolean active) {
        if (!active || history == null) {
            updateLiveRoom(controller.activeRoom());
            return;
        }
        updatingList = true;
        moveListModel.clear();
        for (ReplayStepView step : history.steps()) {
            if (step.ply() == 0) {
                moveListModel.addElement(" 0. Posición inicial");
            } else {
                MoveView m = step.move();
                String sideTag = (step.ply() % 2 == 1) ? "B" : "N";
                moveListModel.addElement(String.format("%2d. [%s] %-9s (%s)", step.ply(), sideTag, m.notation(), m.player()));
            }
        }
        int safe = Math.max(0, Math.min(stepIndex, history.steps().size() - 1));
        moveList.setSelectedIndex(safe);
        moveList.ensureIndexIsVisible(safe);
        updatingList = false;

        ReplayStepView current = history.steps().get(safe);
        updateMaterial(current.material());
        replayStepLabel.setText("REPLAY  •  Jugada " + safe + " de " + (history.steps().size() - 1));
        btnToggleReplay.setText("Salir de Replay (volver a directo)");
        btnToggleReplay.setButtonColors(UiTheme.ACCENT_BRAND, Color.WHITE);
        setReplayButtonsEnabled(true);
    }

    private void updateMaterial(MaterialView material) {
        if (material == null) return;
        materialSummaryLabel.setText("Balance: " + material.summary()
                + "  (B:" + material.whitePoints() + " / N:" + material.blackPoints() + ")");
        capturedWhiteLabel.setText("Capturadas por Blancas: " + formatCaptured(material.capturedByWhite()));
        capturedBlackLabel.setText("Capturadas por Negras: " + formatCaptured(material.capturedByBlack()));
    }

    private String formatCaptured(List<String> pieces) {
        if (pieces == null || pieces.isEmpty()) return "—";
        return String.join(" ", pieces);
    }

    private void setReplayButtonsEnabled(boolean enabled) {
        btnFirst.setEnabled(enabled);
        btnPrev.setEnabled(enabled);
        btnNext.setEnabled(enabled);
        btnLast.setEnabled(enabled);
    }
}
