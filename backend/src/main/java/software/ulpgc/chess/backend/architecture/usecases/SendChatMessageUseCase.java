package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.exceptions.RoomNotFoundException;
import software.ulpgc.chess.backend.architecture.exceptions.ValidationException;
import software.ulpgc.chess.backend.architecture.ports.RoomEventPublisher;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.core.model.ChatMessage;
import software.ulpgc.chess.core.model.Room;

import java.time.Instant;
import java.util.UUID;

public class SendChatMessageUseCase {

    private final RoomRepository repository;
    private final RoomEventPublisher publisher;

    public SendChatMessageUseCase(RoomRepository repository, RoomEventPublisher publisher) {
        this.repository = repository;
        this.publisher = publisher;
    }

    public Room execute(String roomId, String sender, String content) {
        if (sender == null || sender.isBlank() || content == null || content.isBlank()) {
            throw new ValidationException("El remitente y el mensaje de chat son obligatorios");
        }
        Room room = repository.findById(roomId)
                .orElseThrow(() -> new RoomNotFoundException(roomId));

        ChatMessage message = new ChatMessage(
                UUID.randomUUID().toString(),
                sender.trim(),
                content.trim(),
                Instant.now()
        );
        room.addChatMessage(message);
        repository.save(room);
        publisher.publish("CHAT_MESSAGE", room);
        return room;
    }
}
