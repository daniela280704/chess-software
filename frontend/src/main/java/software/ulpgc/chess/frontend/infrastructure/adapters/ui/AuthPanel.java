package software.ulpgc.chess.frontend.infrastructure.adapters.ui;

import software.ulpgc.chess.frontend.architecture.usecases.ChessClientController;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Initial access screen: Sign in, Sign up (with recovery word),
 * Reset password, or Continue as guest.
 * Displays errors solely inside the card with full multiline wrapping.
 */
public class AuthPanel extends JPanel {

    private enum Mode { LOGIN, REGISTER, RECOVERY }

    private final ChessClientController controller;
    private final Runnable onEnterLobby;

    private final JLabel subtitleLabel;
    private final UiTheme.RoundedPanel modeSwitch;
    private final UiTheme.ModernButton tabLoginBtn;
    private final UiTheme.ModernButton tabRegisterBtn;
    private final UiTheme.ModernTextField userField;
    private final JLabel passLabel;
    private final UiTheme.ModernPasswordField passwordField;
    private final JPanel recoveryBlock;
    private final UiTheme.ModernTextField recoveryField;
    private final JLabel recoveryHintLabel;
    private final UiTheme.RoundedPanel errorBanner;
    private final JTextArea errorTextArea;
    private final UiTheme.ModernButton submitBtn;
    private final JButton forgotLinkBtn;
    private final JPanel guestSection;
    private final UiTheme.ModernButton backToLoginBtn;

    private Mode mode = Mode.LOGIN;

    public AuthPanel(ChessClientController controller, Runnable onEnterLobby) {
        this.controller = controller;
        this.onEnterLobby = onEnterLobby;

        setLayout(new GridBagLayout());
        setBackground(UiTheme.BG_CANVAS);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        UiTheme.RoundedPanel card = new UiTheme.RoundedPanel(18, UiTheme.BG_CARD, UiTheme.BORDER_SUBTLE, true);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(26, 32, 26, 32));
        card.setMinimumSize(new Dimension(440, 420));

        // ---- Welcome header ----
        JLabel title = new JLabel("Chess Software", UiTheme.createCrownIcon(UiTheme.ACCENT_BRAND, 26), SwingConstants.CENTER);
        title.setIconTextGap(10);
        title.setFont(UiTheme.font(Font.BOLD, 22));
        title.setForeground(UiTheme.ACCENT_BRAND);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        subtitleLabel = new JLabel("Sign in or sign up to play online", SwingConstants.CENTER);
        subtitleLabel.setFont(UiTheme.font(Font.PLAIN, 13));
        subtitleLabel.setForeground(UiTheme.TEXT_SECONDARY);
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitleLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

        card.add(title);
        card.add(Box.createVerticalStrut(6));
        card.add(subtitleLabel);
        card.add(Box.createVerticalStrut(18));

        // ---- Pill selector: Sign in / Sign up ----
        modeSwitch = new UiTheme.RoundedPanel(12, UiTheme.BG_CANVAS, UiTheme.BORDER_SUBTLE, false);
        modeSwitch.setLayout(new GridLayout(1, 2, 4, 0));
        modeSwitch.setBorder(new EmptyBorder(3, 3, 3, 3));
        modeSwitch.setPreferredSize(new Dimension(380, 40));
        modeSwitch.setMaximumSize(new Dimension(390, 40));
        modeSwitch.setAlignmentX(Component.CENTER_ALIGNMENT);

        tabLoginBtn = UiTheme.createSoftButton("Sign in", UiTheme.ACCENT_BRAND, Color.WHITE);
        tabRegisterBtn = UiTheme.createSoftButton("Sign up", UiTheme.BG_CANVAS, UiTheme.TEXT_SECONDARY);
        tabLoginBtn.addActionListener(e -> setMode(Mode.LOGIN));
        tabRegisterBtn.addActionListener(e -> setMode(Mode.REGISTER));
        modeSwitch.add(tabLoginBtn);
        modeSwitch.add(tabRegisterBtn);

        card.add(modeSwitch);
        card.add(Box.createVerticalStrut(16));

        // ---- Username field (empty by default, without "Player1") ----
        JLabel userLabel = createFieldLabel("Username");
        userField = UiTheme.createTextField("", "Your username (min. 3 characters)");
        userField.setPreferredSize(new Dimension(380, 38));
        userField.setMaximumSize(new Dimension(390, 38));
        userField.setAlignmentX(Component.CENTER_ALIGNMENT);

        // ---- Password field with eye toggle button (show/hide) ----
        passLabel = createFieldLabel("Password");
        passwordField = UiTheme.createPasswordField("Minimum 4 characters");
        passwordField.setPreferredSize(new Dimension(380, 38));
        passwordField.setMaximumSize(new Dimension(390, 38));
        passwordField.setAlignmentX(Component.CENTER_ALIGNMENT);
        passwordField.addActionListener(e -> handleSubmit());

        // ---- Recovery word section (visible in Sign up and Reset password modes) ----
        recoveryBlock = new JPanel();
        recoveryBlock.setLayout(new BoxLayout(recoveryBlock, BoxLayout.Y_AXIS));
        recoveryBlock.setOpaque(false);
        recoveryBlock.setAlignmentX(Component.CENTER_ALIGNMENT);
        recoveryBlock.setMaximumSize(new Dimension(390, 88));

        JLabel recoveryLabel = createFieldLabel("Recovery word");
        recoveryField = UiTheme.createTextField("", "e.g. your pet's name or favorite city");
        recoveryField.setPreferredSize(new Dimension(380, 38));
        recoveryField.setMaximumSize(new Dimension(390, 38));
        recoveryField.setAlignmentX(Component.CENTER_ALIGNMENT);
        recoveryField.addActionListener(e -> handleSubmit());

        recoveryHintLabel = new JLabel("Allows you to reset your password if you forget it.");
        recoveryHintLabel.setFont(UiTheme.font(Font.PLAIN, 11));
        recoveryHintLabel.setForeground(UiTheme.TEXT_MUTED);
        recoveryHintLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        recoveryHintLabel.setMaximumSize(new Dimension(390, 18));

        recoveryBlock.add(Box.createVerticalStrut(10));
        recoveryBlock.add(recoveryLabel);
        recoveryBlock.add(Box.createVerticalStrut(5));
        recoveryBlock.add(recoveryField);
        recoveryBlock.add(Box.createVerticalStrut(4));
        recoveryBlock.add(recoveryHintLabel);

        card.add(userLabel);
        card.add(Box.createVerticalStrut(5));
        card.add(userField);
        card.add(Box.createVerticalStrut(10));
        card.add(passLabel);
        card.add(Box.createVerticalStrut(5));
        card.add(passwordField);
        card.add(recoveryBlock);

        // ---- Full multiline error banner (hidden when there is no error) ----
        errorBanner = new UiTheme.RoundedPanel(10, new Color(253, 240, 241), new Color(235, 195, 200), false);
        errorBanner.setLayout(new BorderLayout());
        errorBanner.setBorder(new EmptyBorder(8, 12, 8, 12));
        errorBanner.setAlignmentX(Component.CENTER_ALIGNMENT);
        errorBanner.setMaximumSize(new Dimension(390, 90));

        errorTextArea = new JTextArea();
        errorTextArea.setEditable(false);
        errorTextArea.setFocusable(false);
        errorTextArea.setOpaque(false);
        errorTextArea.setLineWrap(true);
        errorTextArea.setWrapStyleWord(true);
        errorTextArea.setFont(UiTheme.font(Font.PLAIN, 12));
        errorTextArea.setForeground(UiTheme.STATUS_ERR);
        errorTextArea.setColumns(34);
        errorBanner.add(errorTextArea, BorderLayout.CENTER);
        errorBanner.setVisible(false);

        card.add(Box.createVerticalStrut(12));
        card.add(errorBanner);
        card.add(Box.createVerticalStrut(12));

        // ---- Primary submit button (unified in brand Walnut color) ----
        submitBtn = UiTheme.createButton("Sign in", UiTheme.ACCENT_BRAND);
        submitBtn.setPreferredSize(new Dimension(380, 40));
        submitBtn.setMaximumSize(new Dimension(390, 40));
        submitBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        submitBtn.addActionListener(e -> handleSubmit());
        card.add(submitBtn);

        // ---- Subtle "Forgot password?" link (only in Sign in mode) ----
        forgotLinkBtn = new JButton("Forgot password?");
        forgotLinkBtn.setBorderPainted(false);
        forgotLinkBtn.setContentAreaFilled(false);
        forgotLinkBtn.setFocusPainted(false);
        forgotLinkBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        forgotLinkBtn.setFont(UiTheme.font(Font.PLAIN, 12));
        forgotLinkBtn.setForeground(UiTheme.ACCENT_CODE_TEXT);
        forgotLinkBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        forgotLinkBtn.setBorder(new EmptyBorder(8, 6, 2, 6));
        forgotLinkBtn.addActionListener(e -> setMode(Mode.RECOVERY));
        card.add(forgotLinkBtn);

        // ---- Back button (only in Reset password mode) ----
        backToLoginBtn = UiTheme.createSoftButton("← Back to sign in", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        backToLoginBtn.setPreferredSize(new Dimension(380, 38));
        backToLoginBtn.setMaximumSize(new Dimension(390, 38));
        backToLoginBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        backToLoginBtn.addActionListener(e -> setMode(Mode.LOGIN));
        backToLoginBtn.setVisible(false);
        card.add(Box.createVerticalStrut(8));
        card.add(backToLoginBtn);

        // ---- Divider + Quick guest access ----
        guestSection = new JPanel();
        guestSection.setLayout(new BoxLayout(guestSection, BoxLayout.Y_AXIS));
        guestSection.setOpaque(false);
        guestSection.setAlignmentX(Component.CENTER_ALIGNMENT);
        guestSection.setMaximumSize(new Dimension(390, 74));

        JPanel divider = new JPanel(new BorderLayout(10, 0));
        divider.setOpaque(false);
        divider.setMaximumSize(new Dimension(390, 18));
        JSeparator leftSep = new JSeparator();
        leftSep.setForeground(UiTheme.BORDER_SUBTLE);
        JSeparator rightSep = new JSeparator();
        rightSep.setForeground(UiTheme.BORDER_SUBTLE);
        JLabel orLabel = new JLabel("or", SwingConstants.CENTER);
        orLabel.setFont(UiTheme.font(Font.PLAIN, 11));
        orLabel.setForeground(UiTheme.TEXT_MUTED);
        leftSep.setPreferredSize(new Dimension(135, 2));
        rightSep.setPreferredSize(new Dimension(135, 2));
        divider.add(leftSep, BorderLayout.WEST);
        divider.add(orLabel, BorderLayout.CENTER);
        divider.add(rightSep, BorderLayout.EAST);

        UiTheme.ModernButton guestBtn = UiTheme.createSoftButton("Continue as guest (no password)", UiTheme.BG_SUBCARD, UiTheme.TEXT_PRIMARY);
        guestBtn.setPreferredSize(new Dimension(380, 38));
        guestBtn.setMaximumSize(new Dimension(390, 38));
        guestBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        guestBtn.addActionListener(e -> handleGuest());

        guestSection.add(Box.createVerticalStrut(6));
        guestSection.add(divider);
        guestSection.add(Box.createVerticalStrut(10));
        guestSection.add(guestBtn);
        card.add(guestSection);

        add(card);
        setMode(Mode.LOGIN);
    }

    public void resetForLogin(String suggestedUsername) {
        if (suggestedUsername != null && !suggestedUsername.isBlank()
                && !"Player1".equalsIgnoreCase(suggestedUsername.trim())) {
            userField.setText(suggestedUsername.trim());
        } else {
            userField.setText("");
        }
        passwordField.setText("");
        passwordField.setPasswordVisible(false);
        recoveryField.setText("");
        clearError();
        setMode(Mode.LOGIN);
    }

    public void showInlineError(String message) {
        if (message == null || message.isBlank()) {
            clearError();
            return;
        }
        errorTextArea.setText(message.trim());
        errorBanner.setVisible(true);
        revalidate();
        repaint();
    }

    private void clearError() {
        errorTextArea.setText("");
        errorBanner.setVisible(false);
        revalidate();
        repaint();
    }

    private void setMode(Mode nextMode) {
        this.mode = nextMode;
        passwordField.setPasswordVisible(false);
        clearError();

        boolean isLogin = nextMode == Mode.LOGIN;
        boolean isRegister = nextMode == Mode.REGISTER;
        boolean isRecovery = nextMode == Mode.RECOVERY;

        modeSwitch.setVisible(!isRecovery);
        tabLoginBtn.setButtonColors(isLogin ? UiTheme.ACCENT_BRAND : UiTheme.BG_CANVAS,
                isLogin ? Color.WHITE : UiTheme.TEXT_SECONDARY);
        tabRegisterBtn.setButtonColors(isRegister ? UiTheme.ACCENT_BRAND : UiTheme.BG_CANVAS,
                isRegister ? Color.WHITE : UiTheme.TEXT_SECONDARY);

        if (isLogin) {
            subtitleLabel.setText("Sign in or sign up to play online");
            passLabel.setText("Password");
            passwordField.setPlaceholder("Your password");
            submitBtn.setText("Sign in");
        } else if (isRegister) {
            subtitleLabel.setText("Create your account to protect your profile and games");
            passLabel.setText("Password");
            passwordField.setPlaceholder("Minimum 4 characters");
            recoveryHintLabel.setText("Allows you to reset your password if you forget it.");
            submitBtn.setText("Sign up");
        } else {
            subtitleLabel.setText("Enter your recovery word and a new password");
            passLabel.setText("New password");
            passwordField.setPlaceholder("New password (min. 4 characters)");
            recoveryHintLabel.setText("Enter the word you chose when signing up.");
            submitBtn.setText("Reset password");
        }

        recoveryBlock.setVisible(isRegister || isRecovery);
        forgotLinkBtn.setVisible(isLogin);
        guestSection.setVisible(!isRecovery);
        backToLoginBtn.setVisible(isRecovery);
        revalidate();
        repaint();
    }

    private void handleSubmit() {
        String user = userField.getText().trim();
        String pass = new String(passwordField.getPassword());
        String recovery = recoveryField.getText().trim();

        if (user.isBlank() || pass.isBlank()) {
            showInlineError("Please enter your username and password.");
            return;
        }
        if (mode == Mode.REGISTER && recovery.length() < 3) {
            showInlineError("Please enter a recovery word of at least 3 characters in case you forget your password.");
            return;
        }
        if (mode == Mode.RECOVERY && recovery.isBlank()) {
            showInlineError("Please enter your account's recovery word.");
            return;
        }

        clearError();
        boolean ok = switch (mode) {
            case LOGIN -> controller.login(user, pass);
            case REGISTER -> controller.register(user, pass, recovery);
            case RECOVERY -> controller.resetPassword(user, recovery, pass);
        };
        if (ok) {
            passwordField.setText("");
            passwordField.setPasswordVisible(false);
            recoveryField.setText("");
            onEnterLobby.run();
        }
    }

    private void handleGuest() {
        String user = userField.getText().trim();
        if (user.isBlank()) {
            showInlineError("Enter a username to continue as guest.");
            return;
        }
        clearError();
        passwordField.setText("");
        passwordField.setPasswordVisible(false);
        recoveryField.setText("");
        controller.setUsername(user);
        onEnterLobby.run();
    }

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.font(Font.BOLD, 12));
        label.setForeground(UiTheme.TEXT_SECONDARY);
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        label.setMaximumSize(new Dimension(390, 18));
        label.setHorizontalAlignment(SwingConstants.LEFT);
        return label;
    }
}
