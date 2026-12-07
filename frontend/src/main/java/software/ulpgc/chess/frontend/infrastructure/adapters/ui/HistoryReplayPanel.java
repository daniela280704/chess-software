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

    private static final Color CARD_BG = new Color(34, 40, 52);
    private static final Color TEXT_LIGHT = new Color(235, 240, 248);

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
        setLayout(new BorderLayout(8, 10));
        setBackground(CARD_BG);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(55, 64, 80)),
                new EmptyBorder(10, 12, 10, 12)
        ));

        // ---- Evaluador de material ----
        JPanel materialBox = new JPanel(new GridLayout(3, 1, 2, 3));
        materialBox.setBackground(new Color(26, 31, 41));
        materialBox.setBorder(new EmptyBorder(8, 10, 8, 10));

        materialSummaryLabel = new JLabel("Balance material: Igualado (0)");
        materialSummaryLabel.setForeground(new Color(128, 212, 165));
        materialSummaryLabel.setFont(new Font("SansSerif", Font.BOLD, 13));

        capturedWhiteLabel = new JLabel("Capturadas por Blancas: —");
        capturedWhiteLabel.setForeground(TEXT_LIGHT);
        capturedWhiteLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));

        capturedBlackLabel = new JLabel("Capturadas por Negras: —");
        capturedBlackLabel.setForeground(TEXT_LIGHT);
        capturedBlackLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));

        materialBox.add(materialSummaryLabel);
        materialBox.add(capturedWhiteLabel);
        materialBox.add(capturedBlackLabel);
        add(materialBox, BorderLayout.NORTH);

        // ---- Lista de movimientos ----
        moveListModel = new DefaultListModel<>();
        moveList = new JList<>(moveListModel);
        moveList.setBackground(new Color(24, 28, 36));
        moveList.setForeground(TEXT_LIGHT);
        moveList.setFont(new Font("Monospaced", Font.PLAIN, 13));
        moveList.setSelectionBackground(new Color(66, 135, 245));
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
                BorderFactory.createLineBorder(new Color(55, 64, 80)),
                "Histórico de movimientos",
                0, 0, new Font("SansSerif", Font.BOLD, 12), new Color(180, 198, 224)
        ));
        scroll.setBackground(CARD_BG);
        add(scroll, BorderLayout.CENTER);

        // ---- Controles de Replay ----
        JPanel replayControls = new JPanel(new BorderLayout(6, 6));
        replayControls.setOpaque(false);

        replayStepLabel = new JLabel("En directo", SwingConstants.CENTER);
        replayStepLabel.setForeground(new Color(180, 198, 224));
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

        btnToggleReplay = new JButton("Abrir Replay / Histórico");
        btnToggleReplay.setBackground(new Color(196, 132, 42));
        btnToggleReplay.setForeground(Color.WHITE);
        btnToggleReplay.setFocusPainted(false);
        btnToggleReplay.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnToggleReplay.setBorder(new EmptyBorder(8, 10, 8, 10));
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
        btnToggleReplay.setBackground(new Color(196, 132, 42));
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
        btnToggleReplay.setBackground(new Color(56, 128, 214));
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
        JButton b = new JButton(label);
        b.setBackground(new Color(56, 66, 84));
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setFont(new Font("SansSerif", Font.BOLD, 12));
        return b;
    }
}
