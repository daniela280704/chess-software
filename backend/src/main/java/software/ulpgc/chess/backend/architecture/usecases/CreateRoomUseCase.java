package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.exceptions.ValidationException;
import software.ulpgc.chess.backend.architecture.ports.RoomEventPublisher;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.core.model.Player;
import software.ulpgc.chess.core.model.Room;

import java.security.SecureRandom;
import java.util.UUID;

public class CreateRoomUseCase {

    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final RoomRepository repository;
    private final RoomEventPublisher publisher;

    public CreateRoomUseCase(RoomRepository repository, RoomEventPublisher publisher) {
        this.repository = repository;
        this.publisher = publisher;
    }

    public Room execute(String roomName, String creatorUsername) {
        if (creatorUsername == null || creatorUsername.isBlank()) {
            throw new ValidationException("El nombre del usuario creador es obligatorio");
        }
        String cleanName = (roomName == null || roomName.isBlank())
                ? "Sala de " + creatorUsername.trim()
                : roomName.trim();

        String id = UUID.randomUUID().toString();
        String code = generateUniqueCode();
        Room room = Room.create(id, code, cleanName, Player.of(creatorUsername));
        repository.save(room);
        publisher.publish("ROOM_CREATED", room);
        return room;
    }

    private String generateUniqueCode() {
        for (int attempt = 0; attempt < 20; attempt++) {
            StringBuilder sb = new StringBuilder(6);
            for (int i = 0; i < 6; i++) {
                sb.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
            }
            String candidate = sb.toString();
            if (repository.findByCode(candidate).isEmpty()) {
                return candidate;
            }
        }
        return UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}
