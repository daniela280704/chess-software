package software.ulpgc.chess.frontend.infrastructure.adapters.ui;

import software.ulpgc.chess.frontend.architecture.usecases.ChessClientController;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Pantalla inicial de acceso (Iniciar sesión, Crear cuenta o Continuar como invitado).
 * Se muestra antes del Lobby para mantener la experiencia clara y sin controles duplicados.
 */
public class AuthPanel extends JPanel {

    private final ChessClientController controller;
    private final Runnable onEnterLobby;

    private final UiTheme.ModernButton tabLoginBtn;
    private final UiTheme.ModernButton tabRegisterBtn;
    private final UiTheme.ModernTextField userField;
    private final JPasswordField passwordField;
    private final UiTheme.ModernButton submitBtn;
    private final JLabel feedbackLabel;

    private boolean registerMode = false;

    public AuthPanel(ChessClientController controller, Runnable onEnterLobby) {
        this.controller = controller;
        this.onEnterLobby = onEnterLobby;

        setLayout(new GridBagLayout());
        setBackground(UiTheme.BG_CANVAS);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        UiTheme.RoundedPanel card = new UiTheme.RoundedPanel(18, UiTheme.BG_CARD, UiTheme.BORDER_SUBTLE, true);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(28, 32, 28, 32));
        card.setPreferredSize(new Dimension(460, 450));
        card.setMaximumSize(new Dimension(470, 490));

        // ---- Cabecera de bienvenida ----
        JLabel title = new JLabel("Chess Software", UiTheme.createCrownIcon(UiTheme.ACCENT_BRAND, 26), SwingConstants.CENTER);
        title.setIconTextGap(10);
        title.setFont(UiTheme.font(Font.BOLD, 22));
        title.setForeground(UiTheme.ACCENT_BRAND);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("Inicia sesión o crea tu cuenta para jugar online", SwingConstants.CENTER);
        subtitle.setFont(UiTheme.font(Font.PLAIN, 13));
        subtitle.setForeground(UiTheme.TEXT_SECONDARY);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitle.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

        card.add(title);
        card.add(Box.createVerticalStrut(6));
        card.add(subtitle);
        card.add(Box.createVerticalStrut(20));

        // ---- Selector tipo píldora: Iniciar sesión / Crear cuenta ----
        UiTheme.RoundedPanel modeSwitch = new UiTheme.RoundedPanel(12, UiTheme.BG_CANVAS, UiTheme.BORDER_SUBTLE, false);
        modeSwitch.setLayout(new GridLayout(1, 2, 4, 0));
        modeSwitch.setBorder(new EmptyBorder(3, 3, 3, 3));
        modeSwitch.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        modeSwitch.setAlignmentX(Component.CENTER_ALIGNMENT);

        tabLoginBtn = UiTheme.createSoftButton("Iniciar sesión", UiTheme.ACCENT_BRAND, Color.WHITE);
        tabRegisterBtn = UiTheme.createSoftButton("Crear cuenta", UiTheme.BG_CANVAS, UiTheme.TEXT_SECONDARY);
        tabLoginBtn.addActionListener(e -> setRegisterMode(false));
        tabRegisterBtn.addActionListener(e -> setRegisterMode(true));
        modeSwitch.add(tabLoginBtn);
        modeSwitch.add(tabRegisterBtn);

        card.add(modeSwitch);
        card.add(Box.createVerticalStrut(18));

        // ---- Campos Usuario y Contraseña ----
        JLabel userLabel = createFieldLabel("Usuario");
        userField = UiTheme.createTextField(controller.username(), "Ej. Daniela (mín. 3 caracteres)");
        userField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        userField.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel passLabel = createFieldLabel("Contraseña");
        passwordField = new JPasswordField();
        passwordField.setFont(UiTheme.font(Font.PLAIN, 13));
        passwordField.setBackground(UiTheme.BG_INPUT);
        passwordField.setForeground(UiTheme.TEXT_PRIMARY);
        passwordField.setCaretColor(UiTheme.TEXT_PRIMARY);
        passwordField.putClientProperty("JTextField.placeholderText", "Mínimo 4 caracteres");
        passwordField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER_SUBTLE, 1, true),
                new EmptyBorder(8, 12, 8, 12)
        ));
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        passwordField.setAlignmentX(Component.CENTER_ALIGNMENT);
        passwordField.addActionListener(e -> handleSubmit());

        card.add(userLabel);
        card.add(Box.createVerticalStrut(5));
        card.add(userField);
        card.add(Box.createVerticalStrut(12));
        card.add(passLabel);
        card.add(Box.createVerticalStrut(5));
        card.add(passwordField);
        card.add(Box.createVerticalStrut(10));

        // ---- Mensaje de error/ayuda en línea ----
        feedbackLabel = new JLabel(" ");
        feedbackLabel.setFont(UiTheme.font(Font.PLAIN, 12));
        feedbackLabel.setForeground(UiTheme.STATUS_ERR);
        feedbackLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(feedbackLabel);
        card.add(Box.createVerticalStrut(10));

        // ---- Botón principal ----
        submitBtn = UiTheme.createButton("Iniciar sesión", UiTheme.ACCENT_EMERALD);
        submitBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        submitBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        submitBtn.addActionListener(e -> handleSubmit());
        card.add(submitBtn);
        card.add(Box.createVerticalStrut(14));

        // ---- Separador + Acceso rápido como invitado ----
        JPanel divider = new JPanel(new BorderLayout(10, 0));
        divider.setOpaque(false);
        divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
        divider.setAlignmentX(Component.CENTER_ALIGNMENT);
        JSeparator leftSep = new JSeparator();
        leftSep.setForeground(UiTheme.BORDER_SUBTLE);
        JSeparator rightSep = new JSeparator();
        rightSep.setForeground(UiTheme.BORDER_SUBTLE);
        JLabel orLabel = new JLabel("o bien");
        orLabel.setFont(UiTheme.font(Font.PLAIN, 11));
        orLabel.setForeground(UiTheme.TEXT_MUTED);
        divider.add(leftSep, BorderLayout.WEST);
        divider.add(orLabel, BorderLayout.CENTER);
        divider.add(rightSep, BorderLayout.EAST);
        orLabel.setHorizontalAlignment(SwingConstants.CENTER);
        leftSep.setPreferredSize(new Dimension(130, 2));
        rightSep.setPreferredSize(new Dimension(130, 2));

        card.add(divider);
        card.add(Box.createVerticalStrut(12));

        UiTheme.ModernButton guestBtn = UiTheme.createSoftButton("Continuar como invitado (sin contraseña)", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        guestBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        guestBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        guestBtn.addActionListener(e -> handleGuest());
        card.add(guestBtn);

        add(card);
        setRegisterMode(false);
    }

    public void resetForLogin(String suggestedUsername) {
        if (suggestedUsername != null && !suggestedUsername.isBlank()) {
            userField.setText(suggestedUsername);
        }
        passwordField.setText("");
        feedbackLabel.setText(" ");
        setRegisterMode(false);
    }

    public void showInlineError(String message) {
        feedbackLabel.setText(message != null ? message : " ");
    }

    private void setRegisterMode(boolean register) {
        this.registerMode = register;
        feedbackLabel.setText(" ");
        tabLoginBtn.setButtonColors(!register ? UiTheme.ACCENT_BRAND : UiTheme.BG_CANVAS,
                !register ? Color.WHITE : UiTheme.TEXT_SECONDARY);
        tabRegisterBtn.setButtonColors(register ? UiTheme.ACCENT_BRAND : UiTheme.BG_CANVAS,
                register ? Color.WHITE : UiTheme.TEXT_SECONDARY);
        submitBtn.setText(register ? "Crear cuenta y entrar" : "Iniciar sesión");
        submitBtn.setButtonColors(register ? UiTheme.ACCENT_EMERALD : UiTheme.ACCENT_INDIGO, Color.WHITE);
    }

    private void handleSubmit() {
        String user = userField.getText().trim();
        String pass = new String(passwordField.getPassword());
        if (user.isBlank() || pass.isBlank()) {
            feedbackLabel.setText("Introduce tu usuario y contraseña.");
            return;
        }
        feedbackLabel.setText(" ");
        boolean ok = registerMode
                ? controller.register(user, pass)
                : controller.login(user, pass);
        if (ok) {
            passwordField.setText("");
            onEnterLobby.run();
        }
    }

    private void handleGuest() {
        String user = userField.getText().trim();
        if (user.isBlank()) {
            feedbackLabel.setText("Escribe un nombre de usuario para entrar como invitado.");
            return;
        }
        feedbackLabel.setText(" ");
        passwordField.setText("");
        controller.setUsername(user);
        onEnterLobby.run();
    }

    private JLabel createFieldLabel(String text) {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.font(Font.BOLD, 12));
        label.setForeground(UiTheme.TEXT_SECONDARY);
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
        label.setHorizontalAlignment(SwingConstants.LEFT);
        return label;
    }
}
