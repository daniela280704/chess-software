package software.ulpgc.chess.frontend.infrastructure.adapters.ui;

import software.ulpgc.chess.frontend.architecture.model.FrontendModels.ChatMessageView;
import software.ulpgc.chess.frontend.architecture.usecases.ChessClientController;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * Panel de chat en tiempo real adaptable para los jugadores y espectadores de una sala.
 */
public class ChatPanel extends JPanel {

    private final JTextArea chatArea;
    private final JTextField inputField;

    public ChatPanel(ChessClientController controller) {
        setLayout(new BorderLayout(6, 6));
        setMinimumSize(new Dimension(200, 120));
        setBackground(UiTheme.BG_CARD);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER_SUBTLE, 1, true),
                new EmptyBorder(8, 10, 8, 10)
        ));

        JLabel title = new JLabel("Chat de sala");
        title.setForeground(UiTheme.TEXT_SECONDARY);
        title.setFont(new Font("SansSerif", Font.BOLD, 12));
        add(title, BorderLayout.NORTH);

        chatArea = new JTextArea(5, 18);
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        chatArea.setBackground(UiTheme.BG_INPUT);
        chatArea.setForeground(UiTheme.TEXT_PRIMARY);
        chatArea.setFont(new Font("SansSerif", Font.PLAIN, 12));
        chatArea.setBorder(new EmptyBorder(6, 8, 6, 8));

        JScrollPane scroll = new JScrollPane(chatArea);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER_SUBTLE));
        add(scroll, BorderLayout.CENTER);

        JPanel inputRow = new JPanel(new BorderLayout(6, 0));
        inputRow.setOpaque(false);
        inputField = UiTheme.createTextField("");

        JButton sendBtn = UiTheme.createButton("Enviar", UiTheme.ACCENT_INDIGO);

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
