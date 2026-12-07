package software.ulpgc.chess.frontend.infrastructure.adapters.ui;

import software.ulpgc.chess.frontend.architecture.model.FrontendModels.ChatMessageView;
import software.ulpgc.chess.frontend.architecture.usecases.ChessClientController;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * Panel de chat en tiempo real para los jugadores y espectadores de una sala.
 */
public class ChatPanel extends JPanel {

    private static final Color CARD_BG = new Color(34, 40, 52);
    private static final Color TEXT_LIGHT = new Color(235, 240, 248);

    private final JTextArea chatArea;
    private final JTextField inputField;

    public ChatPanel(ChessClientController controller) {
        setLayout(new BorderLayout(6, 6));
        setBackground(CARD_BG);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(55, 64, 80)),
                new EmptyBorder(8, 10, 8, 10)
        ));

        JLabel title = new JLabel("Chat de sala");
        title.setForeground(new Color(180, 198, 224));
        title.setFont(new Font("SansSerif", Font.BOLD, 12));
        add(title, BorderLayout.NORTH);

        chatArea = new JTextArea(6, 20);
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        chatArea.setBackground(new Color(24, 28, 36));
        chatArea.setForeground(TEXT_LIGHT);
        chatArea.setFont(new Font("SansSerif", Font.PLAIN, 12));
        add(new JScrollPane(chatArea), BorderLayout.CENTER);

        JPanel inputRow = new JPanel(new BorderLayout(6, 0));
        inputRow.setOpaque(false);
        inputField = new JTextField();
        inputField.setBackground(new Color(22, 26, 34));
        inputField.setForeground(TEXT_LIGHT);
        inputField.setCaretColor(Color.WHITE);
        inputField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(65, 76, 94)),
                new EmptyBorder(5, 8, 5, 8)
        ));

        JButton sendBtn = new JButton("Enviar");
        sendBtn.setBackground(new Color(66, 135, 245));
        sendBtn.setForeground(Color.WHITE);
        sendBtn.setFocusPainted(false);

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
