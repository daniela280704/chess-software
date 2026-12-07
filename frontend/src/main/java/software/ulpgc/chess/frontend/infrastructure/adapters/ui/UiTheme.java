package software.ulpgc.chess.frontend.infrastructure.adapters.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Paleta de colores unificada y utilidades de estilo/layout responsivo (DRY + SRP).
 * Tema: "Marfil & Nogal" (Tema Claro Elegante con fondo crema suave y tablero de madera cálida).
 */
public final class UiTheme {

    // Fondos y superficies claras cálidas
    public static final Color BG_CANVAS = new Color(246, 242, 234);     // #F6F2EA Crema alabastro
    public static final Color BG_HEADER = new Color(236, 228, 214);     // #ECE4D6 Pergamino suave
    public static final Color BG_CARD = new Color(255, 253, 249);       // #FFFDF9 Marfil limpio
    public static final Color BG_SUBCARD = new Color(250, 246, 238);    // #FAF6EE Crema claro
    public static final Color BG_ALT_ROW = new Color(243, 236, 223);    // #F3ECDF Fila alterna suave
    public static final Color BG_INPUT = new Color(255, 255, 255);      // #FFFFFF Blanco limpio
    public static final Color BORDER_SUBTLE = new Color(216, 204, 184); // #D8CCB8 Arena cálida

    // Tipografía cálida de alto contraste
    public static final Color TEXT_PRIMARY = new Color(43, 36, 29);     // #2B241D Expreso oscuro
    public static final Color TEXT_SECONDARY = new Color(107, 91, 75);  // #6B5B4B Nogal medio
    public static final Color TEXT_MUTED = new Color(138, 122, 106);    // #8A7A6A Piedra cálida

    // Acentos elegantes y armónicos sobre fondo crema
    public static final Color ACCENT_EMERALD = new Color(61, 122, 90);  // #3D7A5A Verde bosque
    public static final Color ACCENT_INDIGO = new Color(59, 103, 140);  // #3B678C Azul pizarra clásico
    public static final Color ACCENT_VIOLET = new Color(123, 92, 135);  // #7B5C87 Ciruela suave
    public static final Color ACCENT_AMBER = new Color(196, 131, 41);   // #C48329 Ámbar miel
    public static final Color ACCENT_ROSE = new Color(181, 75, 85);     // #B54B55 Burdeos suave
    public static final Color ACCENT_SLATE = new Color(118, 104, 90);   // #76685A Topo cálido
    public static final Color ACCENT_BRAND = new Color(122, 74, 36);    // #7A4A24 Caoba marca
    public static final Color ACCENT_CODE_TEXT = new Color(154, 91, 26);// #9A5B1A Bronce legible
    public static final Color BADGE_TURN_BG = new Color(243, 226, 186); // #F3E2BA Oro suave
    public static final Color BADGE_TURN_FG = new Color(90, 59, 18);    // #5A3B12 Nogal texto
    public static final Color TABLE_SELECT_BG = new Color(224, 206, 178);
    public static final Color STATUS_OK = new Color(37, 107, 69);       // #256B45 Verde lectura
    public static final Color STATUS_ERR = new Color(179, 58, 68);      // #B33A44 Carmesí lectura

    // Tablero clásico de madera cálida (Arce crema + Nogal miel)
    public static final Color BOARD_LIGHT = new Color(243, 227, 199);       // #F3E3C7 Arce crema
    public static final Color BOARD_DARK = new Color(184, 132, 86);         // #B88456 Nogal cálido
    public static final Color BOARD_LAST_LIGHT = new Color(239, 217, 126);  // #EFD97E Arena dorada
    public static final Color BOARD_LAST_DARK = new Color(207, 168, 70);    // #CFA846 Ocre suave
    public static final Color BOARD_SELECTED = new Color(230, 194, 76);     // #E6C24C Dorado selección
    public static final Color BOARD_FRAME = new Color(92, 64, 40);          // #5C4028 Marco nogal oscuro
    public static final Color BOARD_FRAME_REPLAY = new Color(59, 103, 140); // #3B678C Marco replay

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
        UIManager.put("TabbedPane.focus", ACCENT_BRAND);
        UIManager.put("TabbedPane.borderHightlightColor", BORDER_SUBTLE);
        UIManager.put("TabbedPane.darkShadow", BORDER_SUBTLE);
        UIManager.put("SplitPane.background", BG_CANVAS);
        UIManager.put("SplitPaneDivider.border", BorderFactory.createEmptyBorder());
        UIManager.put("OptionPane.background", BG_CARD);
        UIManager.put("Panel.background", BG_CANVAS);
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
        tf.setCaretColor(TEXT_PRIMARY);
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
