package software.ulpgc.chess.frontend.infrastructure.adapters.ui;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Sistema de diseño moderno (Tema "Marfil & Nogal") con FlatLaf y componentes
 * personalizados Graphics2D: tarjetas elevadas, botones con hover, campos redondeados
 * con placeholder, insignias (pills) y WrapLayout responsivo.
 */
public final class UiTheme {

    // Fondos y superficies claras cálidas
    public static final Color BG_CANVAS = new Color(246, 242, 234);     // #F6F2EA Crema alabastro
    public static final Color BG_HEADER = new Color(255, 253, 249);     // #FFFDF9 Cabecera limpia
    public static final Color BG_CARD = new Color(255, 253, 249);       // #FFFDF9 Tarjeta marfil
    public static final Color BG_SUBCARD = new Color(249, 245, 237);    // #F9F5ED Subsuperficie cálida
    public static final Color BG_ALT_ROW = new Color(248, 244, 236);    // #F8F4EC Fila alterna sutil
    public static final Color BG_INPUT = new Color(255, 255, 255);      // #FFFFFF Campo blanco
    public static final Color BORDER_SUBTLE = new Color(224, 214, 198); // #E0D6C6 Borde fino
    public static final Color BORDER_FOCUS = new Color(154, 91, 26);    // #9A5B1A Foco cálido

    // Tipografía cálida moderna
    public static final String FONT_FAMILY = resolveUiFont();
    public static final Color TEXT_PRIMARY = new Color(39, 32, 26);     // #27201A Expreso
    public static final Color TEXT_SECONDARY = new Color(108, 93, 78);  // #6C5D4E Nogal medio
    public static final Color TEXT_MUTED = new Color(148, 134, 118);    // #948676 Piedra suave

    // Acentos semánticos
    public static final Color ACCENT_EMERALD = new Color(56, 128, 92);  // #38805C Verde bosque
    public static final Color ACCENT_INDIGO = new Color(58, 102, 144);  // #3A6690 Azul pizarra
    public static final Color ACCENT_VIOLET = new Color(122, 92, 140);  // #7A5C8C Ciruela suave
    public static final Color ACCENT_AMBER = new Color(198, 132, 42);   // #C6842A Ámbar miel
    public static final Color ACCENT_ROSE = new Color(186, 74, 86);     // #BA4A56 Burdeos suave
    public static final Color ACCENT_SLATE = new Color(116, 104, 92);   // #74685C Topo cálido
    public static final Color ACCENT_BRAND = new Color(115, 68, 32);    // #734420 Caoba
    public static final Color ACCENT_CODE_TEXT = new Color(154, 91, 26);// #9A5B1A Bronce
    public static final Color BADGE_TURN_BG = new Color(246, 232, 198); // #F6E8C6 Oro suave
    public static final Color BADGE_TURN_FG = new Color(92, 60, 18);    // #5C3C12 Nogal texto
    public static final Color TABLE_SELECT_BG = new Color(235, 223, 203);
    public static final Color STATUS_OK = new Color(38, 114, 74);
    public static final Color STATUS_ERR = new Color(180, 56, 66);

    // Tablero clásico de madera cálida (Arce crema + Nogal miel)
    public static final Color BOARD_LIGHT = new Color(243, 227, 199);       // #F3E3C7
    public static final Color BOARD_DARK = new Color(184, 132, 86);         // #B88456
    public static final Color BOARD_LAST_LIGHT = new Color(242, 222, 134);  // #F2DE86
    public static final Color BOARD_LAST_DARK = new Color(209, 170, 74);    // #D1AA4A
    public static final Color BOARD_SELECTED = new Color(234, 198, 78);     // #EAC64E
    public static final Color BOARD_FRAME = new Color(92, 64, 40);          // #5C4028
    public static final Color BOARD_FRAME_REPLAY = new Color(58, 102, 144); // #3A6690

    private UiTheme() {
    }

    private static String resolveUiFont() {
        String[] preferred = {"Segoe UI", "Inter", "SF Pro Text", "SansSerif"};
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String candidate : preferred) {
            for (String f : available) {
                if (f.equalsIgnoreCase(candidate)) {
                    return f;
                }
            }
        }
        return "SansSerif";
    }

    public static Font font(int style, int size) {
        return new Font(FONT_FAMILY, style, size);
    }

    public static Font symbolFont(int size) {
        return new Font("Segoe UI Symbol", Font.PLAIN, size);
    }

    public static Icon createCrownIcon(Color color, int size) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                double s = size / 20.0;
                g2.setColor(color);
                java.awt.geom.Path2D crown = new java.awt.geom.Path2D.Double();
                crown.moveTo(x + 2 * s, y + 16 * s);
                crown.lineTo(x + 18 * s, y + 16 * s);
                crown.lineTo(x + 19 * s, y + 6 * s);
                crown.lineTo(x + 14 * s, y + 10 * s);
                crown.lineTo(x + 10 * s, y + 4 * s);
                crown.lineTo(x + 6 * s, y + 10 * s);
                crown.lineTo(x + 1 * s, y + 6 * s);
                crown.closePath();
                g2.fill(crown);
                g2.fillRoundRect((int) (x + 2 * s), (int) (y + 17 * s), (int) (16 * s), (int) Math.max(2, 2 * s), 2, 2);
                g2.dispose();
            }

            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    /**
     * Icono vectorial de ojo (abierto para mostrar contraseña, tachado para ocultarla).
     */
    public static Icon createEyeIcon(Color color, int size, boolean slashed) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                double s = size / 20.0;
                float stroke = (float) Math.max(1.4, 1.6 * s);
                g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                // Contorno del ojo (dos arcos cuadráticos)
                java.awt.geom.Path2D eye = new java.awt.geom.Path2D.Double();
                eye.moveTo(x + 2.0 * s, y + 10.0 * s);
                eye.quadTo(x + 10.0 * s, y + 3.0 * s, x + 18.0 * s, y + 10.0 * s);
                eye.quadTo(x + 10.0 * s, y + 17.0 * s, x + 2.0 * s, y + 10.0 * s);
                g2.draw(eye);

                // Pupila central
                double r = 2.7 * s;
                g2.fill(new java.awt.geom.Ellipse2D.Double(x + 10.0 * s - r, y + 10.0 * s - r, r * 2, r * 2));

                if (slashed) {
                    // Línea diagonal de ocultación con pequeño halo del color del fondo para mayor nitidez
                    g2.setColor(BG_INPUT);
                    g2.setStroke(new BasicStroke(stroke + 1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(new java.awt.geom.Line2D.Double(x + 3.5 * s, y + 16.5 * s, x + 16.5 * s, y + 3.5 * s));
                    g2.setColor(color);
                    g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(new java.awt.geom.Line2D.Double(x + 3.5 * s, y + 16.5 * s, x + 16.5 * s, y + 3.5 * s));
                }
                g2.dispose();
            }

            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    public static void applyLookAndFeel() {
        try {
            FlatLightLaf.setup();
        } catch (Exception ignored) {
        }
        UIManager.put("Component.arc", 10);
        UIManager.put("Button.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.width", 8);
        UIManager.put("ScrollBar.thumb", new Color(200, 188, 170));
        UIManager.put("ScrollBar.hoverThumbColor", new Color(172, 158, 138));
        UIManager.put("ScrollBar.track", BG_CARD);
        UIManager.put("SplitPane.background", BG_CANVAS);
        UIManager.put("SplitPaneDivider.gripDotCount", 3);
        UIManager.put("SplitPaneDivider.gripColor", BORDER_SUBTLE);
        UIManager.put("Panel.background", BG_CANVAS);
        UIManager.put("OptionPane.background", BG_CARD);
    }

    public static RoundedPanel createCard(String title) {
        RoundedPanel panel = new RoundedPanel(16, BG_CARD, BORDER_SUBTLE, true);
        panel.setLayout(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(14, 16, 14, 16));
        if (title != null && !title.isBlank()) {
            JLabel lbl = new JLabel(title);
            lbl.setForeground(TEXT_SECONDARY);
            lbl.setFont(font(Font.BOLD, 12));
            panel.add(lbl, BorderLayout.NORTH);
        }
        return panel;
    }

    public static ModernTextField createTextField(String initialText, String placeholder) {
        return new ModernTextField(initialText, placeholder);
    }

    public static ModernTextField createTextField(String initialText) {
        return new ModernTextField(initialText, "");
    }

    public static ModernPasswordField createPasswordField(String placeholder) {
        return new ModernPasswordField(placeholder);
    }

    public static ModernButton createButton(String text, Color bg) {
        return new ModernButton(text, bg, Color.WHITE, 10);
    }

    public static ModernButton createSoftButton(String text, Color bg, Color fg) {
        return new ModernButton(text, bg, fg, 10);
    }

    public static PillBadge createBadge(String text, Color bg, Color fg) {
        return new PillBadge(text, bg, fg);
    }

    public static Color blend(Color c1, Color c2, float ratio) {
        float inv = 1f - ratio;
        int r = Math.min(255, Math.max(0, Math.round(c1.getRed() * inv + c2.getRed() * ratio)));
        int g = Math.min(255, Math.max(0, Math.round(c1.getGreen() * inv + c2.getGreen() * ratio)));
        int b = Math.min(255, Math.max(0, Math.round(c1.getBlue() * inv + c2.getBlue() * ratio)));
        return new Color(r, g, b);
    }

    /**
     * Panel con esquinas redondeadas suaves y sombra difusa moderna.
     */
    public static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color fillColor;
        private final Color borderColor;
        private final boolean shadow;

        public RoundedPanel(int radius, Color fillColor, Color borderColor, boolean shadow) {
            this.radius = radius;
            this.fillColor = fillColor;
            this.borderColor = borderColor;
            this.shadow = shadow;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int pad = shadow ? 3 : 0;
            int w = getWidth() - pad * 2;
            int h = getHeight() - pad * 2;

            if (shadow) {
                g2.setColor(new Color(43, 36, 29, 14));
                g2.fill(new RoundRectangle2D.Double(pad, pad + 2, w, h, radius, radius));
                g2.setColor(new Color(43, 36, 29, 8));
                g2.fill(new RoundRectangle2D.Double(pad - 1, pad + 3, w + 2, h + 1, radius + 2, radius + 2));
            }

            g2.setColor(fillColor);
            g2.fill(new RoundRectangle2D.Double(pad, pad, w, h, radius, radius));

            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Double(pad + 0.5, pad + 0.5, w - 1, h - 1, radius, radius));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Botón moderno redondeado con transición suave en hover/press y sin bordes clásicos.
     */
    public static class ModernButton extends JButton {
        private Color baseColor;
        private Color textColor;
        private final int radius;
        private boolean hovered = false;
        private boolean pressed = false;

        public ModernButton(String text, Color baseColor, Color textColor, int radius) {
            super(text);
            this.baseColor = baseColor;
            this.textColor = textColor;
            this.radius = radius;

            setFont(font(Font.BOLD, 12));
            setForeground(textColor);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setBorder(new EmptyBorder(8, 15, 8, 15));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; pressed = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { pressed = true; repaint(); }
                @Override public void mouseReleased(MouseEvent e) { pressed = false; repaint(); }
            });
        }

        public void setButtonColors(Color bg, Color fg) {
            this.baseColor = bg;
            this.textColor = fg;
            setForeground(fg);
            repaint();
        }

        @Override
        public void setBackground(Color bg) {
            if (bg != null) {
                this.baseColor = bg;
            }
            super.setBackground(bg);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color paintColor = baseColor != null ? baseColor : ACCENT_INDIGO;
            if (!isEnabled()) {
                paintColor = blend(paintColor, BG_CANVAS, 0.55f);
            } else if (pressed) {
                paintColor = blend(paintColor, Color.BLACK, 0.14f);
            } else if (hovered) {
                paintColor = blend(paintColor, Color.WHITE, 0.12f);
            }

            g2.setColor(paintColor);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), radius, radius));
            g2.dispose();

            setForeground(isEnabled() ? textColor : blend(textColor, BG_CANVAS, 0.35f));
            super.paintComponent(g);
        }
    }

    /**
     * Campo de texto moderno redondeado con borde animado al enfocar y placeholder.
     */
    public static class ModernTextField extends JTextField {
        private final String placeholder;
        private boolean focused = false;

        public ModernTextField(String text, String placeholder) {
            super(text);
            this.placeholder = placeholder == null ? "" : placeholder;
            setOpaque(false);
            setFont(font(Font.PLAIN, 13));
            setForeground(TEXT_PRIMARY);
            setCaretColor(TEXT_PRIMARY);
            setBorder(new EmptyBorder(8, 12, 8, 12));

            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { focused = true; repaint(); }
                @Override public void focusLost(FocusEvent e) { focused = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(BG_INPUT);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 10, 10));

            g2.setColor(focused ? BORDER_FOCUS : BORDER_SUBTLE);
            g2.setStroke(new BasicStroke(focused ? 1.5f : 1f));
            g2.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 2, getHeight() - 2, 10, 10));
            g2.dispose();

            super.paintComponent(g);

            if (getText().isEmpty() && !placeholder.isEmpty()) {
                Graphics2D gp = (Graphics2D) g.create();
                gp.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                gp.setColor(TEXT_MUTED);
                gp.setFont(getFont());
                Insets ins = getInsets();
                FontMetrics fm = gp.getFontMetrics();
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                gp.drawString(placeholder, ins.left + 1, y);
                gp.dispose();
            }
        }
    }

    /**
     * Campo de contraseña redondeado con placeholder y botón de ojo integrado
     * para alternar entre ocultar y mostrar la contraseña.
     */
    public static class ModernPasswordField extends JPanel {
        private final JPasswordField field;
        private final JButton eyeBtn;
        private final char defaultEchoChar;
        private String placeholder;
        private boolean focused = false;
        private boolean revealed = false;
        private boolean eyeHovered = false;

        public ModernPasswordField(String placeholder) {
            super(new BorderLayout(0, 0));
            this.placeholder = placeholder == null ? "" : placeholder;
            setOpaque(false);

            this.field = new JPasswordField() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    if (getPassword().length == 0 && !ModernPasswordField.this.placeholder.isEmpty()) {
                        Graphics2D gp = (Graphics2D) g.create();
                        gp.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                        gp.setColor(TEXT_MUTED);
                        gp.setFont(getFont());
                        Insets ins = getInsets();
                        FontMetrics fm = gp.getFontMetrics();
                        int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                        gp.drawString(ModernPasswordField.this.placeholder, ins.left + 1, y);
                        gp.dispose();
                    }
                }
            };
            this.defaultEchoChar = field.getEchoChar();
            field.setOpaque(false);
            field.setFont(font(Font.PLAIN, 13));
            field.setForeground(TEXT_PRIMARY);
            field.setCaretColor(TEXT_PRIMARY);
            field.setBorder(new EmptyBorder(8, 12, 8, 4));
            field.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { focused = true; repaint(); }
                @Override public void focusLost(FocusEvent e) { focused = false; repaint(); }
            });

            this.eyeBtn = new JButton();
            eyeBtn.setBorderPainted(false);
            eyeBtn.setContentAreaFilled(false);
            eyeBtn.setFocusPainted(false);
            eyeBtn.setOpaque(false);
            eyeBtn.setFocusable(false);
            eyeBtn.setPreferredSize(new Dimension(38, 36));
            eyeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            eyeBtn.addActionListener(e -> setPasswordVisible(!revealed));
            eyeBtn.addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { eyeHovered = true; updateEyeIcon(); }
                @Override public void mouseExited(MouseEvent e) { eyeHovered = false; updateEyeIcon(); }
            });

            add(field, BorderLayout.CENTER);
            add(eyeBtn, BorderLayout.EAST);
            updateEyeIcon();
        }

        public char[] getPassword() {
            return field.getPassword();
        }

        public void setText(String text) {
            field.setText(text);
        }

        public void setPlaceholder(String placeholder) {
            this.placeholder = placeholder == null ? "" : placeholder;
            field.repaint();
        }

        public void setPasswordVisible(boolean visible) {
            this.revealed = visible;
            field.setEchoChar(visible ? (char) 0 : defaultEchoChar);
            updateEyeIcon();
        }

        public boolean isPasswordVisible() {
            return revealed;
        }

        public void addActionListener(java.awt.event.ActionListener listener) {
            field.addActionListener(listener);
        }

        private void updateEyeIcon() {
            Color iconColor = eyeHovered ? ACCENT_BRAND : TEXT_MUTED;
            eyeBtn.setIcon(createEyeIcon(iconColor, 18, revealed));
            eyeBtn.setToolTipText(revealed ? "Ocultar contraseña" : "Mostrar contraseña");
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(BG_INPUT);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 10, 10));

            g2.setColor(focused ? BORDER_FOCUS : BORDER_SUBTLE);
            g2.setStroke(new BasicStroke(focused ? 1.5f : 1f));
            g2.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 2, getHeight() - 2, 10, 10));
            g2.dispose();

            super.paintComponent(g);
        }
    }

    /**
     * Etiqueta tipo píldora (Pill Badge) para estado de turno, código o modo Replay.
     */
    public static class PillBadge extends JLabel {
        private Color pillBg;

        public PillBadge(String text, Color bg, Color fg) {
            super(text);
            this.pillBg = bg;
            setForeground(fg);
            setFont(font(Font.BOLD, 12));
            setOpaque(false);
            setBorder(new EmptyBorder(5, 12, 5, 12));
        }

        public void setPillStyle(Color bg, Color fg) {
            this.pillBg = bg;
            setForeground(fg);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(pillBg);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
            g2.dispose();
            super.paintComponent(g);
        }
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
