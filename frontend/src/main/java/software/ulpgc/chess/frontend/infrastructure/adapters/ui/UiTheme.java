package software.ulpgc.chess.frontend.infrastructure.adapters.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Paleta de colores unificada y utilidades de estilo/layout responsivo (DRY + SRP).
 * Tema: "Emerald & Midnight" (inspirado en plataformas modernas de ajedrez).
 */
public final class UiTheme {

    // Fondos y superficies
    public static final Color BG_CANVAS = new Color(22, 25, 34);        // #161922
    public static final Color BG_HEADER = new Color(17, 20, 28);        // #11141C
    public static final Color BG_CARD = new Color(32, 37, 51);          // #202533
    public static final Color BG_SUBCARD = new Color(25, 29, 40);       // #191D28
    public static final Color BG_INPUT = new Color(19, 23, 32);         // #131720
    public static final Color BORDER_SUBTLE = new Color(51, 59, 82);    // #333B52

    // Tipografía
    public static final Color TEXT_PRIMARY = new Color(241, 244, 250);  // #F1F4FA
    public static final Color TEXT_SECONDARY = new Color(165, 176, 200);// #A5B0C8
    public static final Color TEXT_MUTED = new Color(124, 136, 162);    // #7C88A2

    // Acentos semánticos
    public static final Color ACCENT_EMERALD = new Color(47, 158, 102); // #2F9E66
    public static final Color ACCENT_INDIGO = new Color(91, 124, 250);  // #5B7CFA
    public static final Color ACCENT_VIOLET = new Color(126, 107, 196); // #7E6BC4
    public static final Color ACCENT_AMBER = new Color(217, 138, 43);   // #D98A2B
    public static final Color ACCENT_ROSE = new Color(201, 74, 90);     // #C94A5A
    public static final Color ACCENT_SLATE = new Color(66, 76, 100);    // #424C64
    public static final Color ACCENT_GOLD_TEXT = new Color(248, 208, 108);
    public static final Color STATUS_OK = new Color(118, 224, 168);
    public static final Color STATUS_ERR = new Color(255, 134, 146);

    // Tablero clásico torneo (Marfil + Verde Salvia)
    public static final Color BOARD_LIGHT = new Color(238, 238, 210);       // #EEEED2
    public static final Color BOARD_DARK = new Color(118, 150, 86);         // #769656
    public static final Color BOARD_LAST_LIGHT = new Color(246, 246, 118);  // #F6F676
    public static final Color BOARD_LAST_DARK = new Color(186, 202, 68);    // #BACA44
    public static final Color BOARD_SELECTED = new Color(244, 216, 86);     // #F4D856
    public static final Color BOARD_FRAME = new Color(43, 50, 68);          // #2B3244
    public static final Color BOARD_FRAME_REPLAY = new Color(91, 124, 250); // #5B7CFA

    private UiTheme() {
    }

    public static void applyLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        UIManager.put("TabbedPane.background", BG_HEADER);
        UIManager.put("TabbedPane.foreground", TEXT_SECONDARY);
        UIManager.put("TabbedPane.selected", BG_CARD);
        UIManager.put("TabbedPane.selectedForeground", TEXT_PRIMARY);
        UIManager.put("TabbedPane.contentAreaColor", BG_CANVAS);
        UIManager.put("TabbedPane.focus", ACCENT_EMERALD);
        UIManager.put("TabbedPane.borderHightlightColor", BORDER_SUBTLE);
        UIManager.put("TabbedPane.darkShadow", BG_HEADER);
        UIManager.put("SplitPane.background", BG_CANVAS);
        UIManager.put("SplitPaneDivider.border", BorderFactory.createEmptyBorder());
    }

    public static JPanel createCard(String title) {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBackground(BG_CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1, true),
                new EmptyBorder(10, 12, 10, 12)
        ));
        if (title != null && !title.isBlank()) {
            JLabel lbl = new JLabel(title);
            lbl.setForeground(TEXT_SECONDARY);
            lbl.setFont(new Font("SansSerif", Font.BOLD, 12));
            panel.add(lbl, BorderLayout.NORTH);
        }
        return panel;
    }

    public static JTextField createTextField(String initialText) {
        JTextField tf = new JTextField(initialText);
        tf.setBackground(BG_INPUT);
        tf.setForeground(TEXT_PRIMARY);
        tf.setCaretColor(Color.WHITE);
        tf.setFont(new Font("SansSerif", Font.PLAIN, 13));
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE),
                new EmptyBorder(6, 9, 6, 9)
        ));
        return tf;
    }

    public static JButton createButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setBorder(new EmptyBorder(7, 13, 7, 13));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    /**
     * FlowLayout con ajuste automático de línea (wrap) para que los botones nunca
     * queden ocultos o recortados al reducir el ancho de la ventana.
     */
    public static class WrapLayout extends FlowLayout {

        public WrapLayout(int align, int hgap, int vgap) {
            super(align, hgap, vgap);
        }

        @Override
        public Dimension preferredLayoutSize(Container target) {
            return layoutSize(target, true);
        }

        @Override
        public Dimension minimumLayoutSize(Container target) {
            Dimension min = layoutSize(target, false);
            min.width -= (getHgap() + 1);
            return min;
        }

        private Dimension layoutSize(Container target, boolean preferred) {
            synchronized (target.getTreeLock()) {
                int targetWidth = target.getSize().width;
                Container container = target;
                while (targetWidth == 0 && container.getParent() != null) {
                    container = container.getParent();
                    targetWidth = container.getSize().width;
                }
                if (targetWidth == 0) {
                    targetWidth = Integer.MAX_VALUE;
                }

                int hgap = getHgap();
                int vgap = getVgap();
                Insets insets = target.getInsets();
                int maxWidth = targetWidth - (insets.left + insets.right + hgap * 2);

                Dimension dim = new Dimension(0, 0);
                int rowWidth = 0;
                int rowHeight = 0;

                int n = target.getComponentCount();
                for (int i = 0; i < n; i++) {
                    Component m = target.getComponent(i);
                    if (m.isVisible()) {
                        Dimension d = preferred ? m.getPreferredSize() : m.getMinimumSize();
                        if (rowWidth + d.width > maxWidth && rowWidth > 0) {
                            addRow(dim, rowWidth, rowHeight);
                            rowWidth = 0;
                            rowHeight = 0;
                        }
                        if (rowWidth != 0) {
                            rowWidth += hgap;
                        }
                        rowWidth += d.width;
                        rowHeight = Math.max(rowHeight, d.height);
                    }
                }
                addRow(dim, rowWidth, rowHeight);
                dim.width += insets.left + insets.right + hgap * 2;
                dim.height += insets.top + insets.bottom + vgap * 2;
                return dim;
            }
        }

        private void addRow(Dimension dim, int rowWidth, int rowHeight) {
            dim.width = Math.max(dim.width, rowWidth);
            if (dim.height > 0) {
                dim.height += getVgap();
            }
            dim.height += rowHeight;
        }
    }
}
