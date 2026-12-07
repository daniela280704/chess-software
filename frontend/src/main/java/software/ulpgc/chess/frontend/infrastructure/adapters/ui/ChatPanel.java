package software.ulpgc.chess.frontend.infrastructure.adapters.ui;

import software.ulpgc.chess.frontend.architecture.model.FrontendModels.ChatMessageView;
import software.ulpgc.chess.frontend.architecture.usecases.ChessClientController;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * Panel moderno de chat en tiempo real con tarjeta elevada y campo redondeado con placeholder.
 */
public class ChatPanel extends UiTheme.RoundedPanel {

    private final JTextArea chatArea;
    private final UiTheme.ModernTextField inputField;

    public ChatPanel(ChessClientController controller) {
        super(16, UiTheme.BG_CARD, UiTheme.BORDER_SUBTLE, true);
        setLayout(new BorderLayout(8, 8));
        setMinimumSize(new Dimension(200, 120));
        setBorder(new EmptyBorder(12, 14, 12, 14));

        JLabel title = new JLabel("CHAT DE SALA");
        title.setForeground(UiTheme.TEXT_SECONDARY);
        title.setFont(UiTheme.font(Font.BOLD, 11));
        add(title, BorderLayout.NORTH);

        chatArea = new JTextArea(5, 18);
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        chatArea.setBackground(UiTheme.BG_SUBCARD);
        chatArea.setForeground(UiTheme.TEXT_PRIMARY);
        chatArea.setFont(UiTheme.font(Font.PLAIN, 12));
        chatArea.setBorder(new EmptyBorder(8, 10, 8, 10));

        JScrollPane scroll = new JScrollPane(chatArea);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(234, 226, 214), 1, true));
        add(scroll, BorderLayout.CENTER);

        JPanel inputRow = new JPanel(new BorderLayout(8, 0));
        inputRow.setOpaque(false);
        inputField = UiTheme.createTextField("", "Escribe un mensaje...");

        UiTheme.ModernButton sendBtn = UiTheme.createButton("Enviar", UiTheme.ACCENT_INDIGO);

        Runnable sendAction = () -> {
            String msg = inputField.getText();
            if (msg != null && !msg.isBlank()) {
                inputField.setText("");
                controller.dispatch(() -> controller.sendChat(msg));
            }
        };
        sendBtn.addActionListener(e -> sendAction.run());
        inputField.addActionListener(e -> sendAction.run());

        inputRow.add(inputField, BorderLayout.CENTER);
        inputRow.add(sendBtn, BorderLayout.EAST);
        add(inputRow, BorderLayout.SOUTH);
    }

    public void updateMessages(List<ChatMessageView> messages) {
        StringBuilder sb = new StringBuilder();
        if (messages != null) {
            for (ChatMessageView msg : messages) {
                sb.append(msg.sender()).append(": ").append(msg.content()).append("\n");
            }
        }
        chatArea.setText(sb.toString());
        chatArea.setCaretPosition(chatArea.getDocument().getLength());
    }
}
