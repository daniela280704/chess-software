package software.ulpgc.chess.frontend.infrastructure.adapters.ui;

import software.ulpgc.chess.frontend.architecture.model.FrontendModels.*;
import software.ulpgc.chess.frontend.architecture.usecases.ChessClientController;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * Panel lateral de Histórico, Modo Replay paso a paso (Patrón Iterator en backend)
 * y Evaluador de Balance Material / Piezas Capturadas (aportación propia).
 */
public class HistoryReplayPanel extends JPanel {

    private final ChessClientController controller;
    private final JLabel materialSummaryLabel;
    private final JLabel capturedWhiteLabel;
    private final JLabel capturedBlackLabel;
    private final JLabel replayStepLabel;
    private final DefaultListModel<String> moveListModel;
    private final JList<String> moveList;
    private final JButton btnFirst;
    private final JButton btnPrev;
    private final JButton btnNext;
    private final JButton btnLast;
    private final JButton btnToggleReplay;

    private boolean updatingList = false;

    public HistoryReplayPanel(ChessClientController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(8, 8));
        setMinimumSize(new Dimension(200, 160));
        setBackground(UiTheme.BG_CARD);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER_SUBTLE, 1, true),
                new EmptyBorder(10, 10, 10, 10)
        ));

        // ---- Evaluador de material ----
        JPanel materialBox = new JPanel(new GridLayout(3, 1, 2, 2));
        materialBox.setBackground(UiTheme.BG_SUBCARD);
        materialBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER_SUBTLE),
                new EmptyBorder(7, 9, 7, 9)
        ));

        materialSummaryLabel = new JLabel("Balance material: Igualado (0)");
        materialSummaryLabel.setForeground(UiTheme.STATUS_OK);
        materialSummaryLabel.setFont(new Font("SansSerif", Font.BOLD, 12));

        capturedWhiteLabel = new JLabel("Capturadas por Blancas: —");
        capturedWhiteLabel.setForeground(UiTheme.TEXT_PRIMARY);
        capturedWhiteLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));

        capturedBlackLabel = new JLabel("Capturadas por Negras: —");
        capturedBlackLabel.setForeground(UiTheme.TEXT_PRIMARY);
        capturedBlackLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));

        materialBox.add(materialSummaryLabel);
        materialBox.add(capturedWhiteLabel);
        materialBox.add(capturedBlackLabel);
        add(materialBox, BorderLayout.NORTH);

        // ---- Lista de movimientos ----
        moveListModel = new DefaultListModel<>();
        moveList = new JList<>(moveListModel);
        moveList.setBackground(UiTheme.BG_INPUT);
        moveList.setForeground(UiTheme.TEXT_PRIMARY);
        moveList.setFont(new Font("Monospaced", Font.PLAIN, 12));
        moveList.setSelectionBackground(UiTheme.ACCENT_INDIGO);
        moveList.setSelectionForeground(Color.WHITE);
        moveList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !updatingList && controller.isReplayMode()) {
                int idx = moveList.getSelectedIndex();
                if (idx >= 0) {
                    controller.setReplayIndex(idx);
                }
            }
        });

        JScrollPane scroll = new JScrollPane(moveList);
        scroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER_SUBTLE),
                "Histórico de movimientos",
                0, 0, new Font("SansSerif", Font.BOLD, 12), UiTheme.TEXT_SECONDARY
        ));
        scroll.setBackground(UiTheme.BG_CARD);
        scroll.getViewport().setBackground(UiTheme.BG_INPUT);
        add(scroll, BorderLayout.CENTER);

        // ---- Controles de Replay ----
        JPanel replayControls = new JPanel(new BorderLayout(6, 6));
        replayControls.setOpaque(false);

        replayStepLabel = new JLabel("En directo", SwingConstants.CENTER);
        replayStepLabel.setForeground(UiTheme.TEXT_SECONDARY);
        replayStepLabel.setFont(new Font("SansSerif", Font.BOLD, 12));

        JPanel navButtons = new JPanel(new GridLayout(1, 4, 6, 0));
        navButtons.setOpaque(false);
        btnFirst = navButton("|<");
        btnPrev = navButton("<");
        btnNext = navButton(">");
        btnLast = navButton(">|");

        btnFirst.addActionListener(e -> controller.replayFirst());
        btnPrev.addActionListener(e -> controller.replayPrev());
        btnNext.addActionListener(e -> controller.replayNext());
        btnLast.addActionListener(e -> controller.replayLast());

        navButtons.add(btnFirst);
        navButtons.add(btnPrev);
        navButtons.add(btnNext);
        navButtons.add(btnLast);

        btnToggleReplay = UiTheme.createButton("Abrir Replay / Histórico", UiTheme.ACCENT_AMBER);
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
                moveListModel.addElement(String.format("%2d. [%s] %-10s (%s)", m.number(), sideTag, m.notation(), m.player()));
            }
        }
        updatingList = false;
        replayStepLabel.setText("En directo (" + (moves == null ? 0 : moves.size()) + " jugadas)");
        btnToggleReplay.setText("Abrir Replay / Histórico");
        btnToggleReplay.setBackground(UiTheme.ACCENT_AMBER);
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
                moveListModel.addElement(String.format("%2d. [%s] %-10s (%s)", step.ply(), sideTag, m.notation(), m.player()));
            }
        }
        int safe = Math.max(0, Math.min(stepIndex, history.steps().size() - 1));
        moveList.setSelectedIndex(safe);
        moveList.ensureIndexIsVisible(safe);
        updatingList = false;

        ReplayStepView current = history.steps().get(safe);
        updateMaterial(current.material());
        replayStepLabel.setText("REPLAY: Jugada " + safe + " / " + (history.steps().size() - 1));
        btnToggleReplay.setText("Salir de Replay (volver a directo)");
        btnToggleReplay.setBackground(UiTheme.ACCENT_INDIGO);
        setReplayButtonsEnabled(true);
    }

    private void updateMaterial(MaterialView material) {
        if (material == null) return;
        materialSummaryLabel.setText("Balance: " + material.summary()
                + " (B:" + material.whitePoints() + " / N:" + material.blackPoints() + ")");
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

    private JButton navButton(String label) {
        return UiTheme.createButton(label, UiTheme.ACCENT_SLATE);
    }
}
