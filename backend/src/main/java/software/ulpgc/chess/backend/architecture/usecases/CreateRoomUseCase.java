package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.exceptions.ValidationException;
import software.ulpgc.chess.backend.architecture.ports.RoomEventPublisher;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.core.model.Game;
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
        return execute(roomName, creatorUsername, null, null);
    }

    public Room execute(String roomName, String creatorUsername, Long initialTimeSeconds, Long incrementSeconds) {
        if (creatorUsername == null || creatorUsername.isBlank()) {
            throw new ValidationException("El nombre del usuario creador es obligatorio");
        }
        long initialTime = initialTimeSeconds != null ? initialTimeSeconds : Game.DEFAULT_INITIAL_TIME_SECONDS;
        long increment = incrementSeconds != null ? incrementSeconds : Game.DEFAULT_INCREMENT_SECONDS;
        if (initialTime < 0 || initialTime > 86400) {
            throw new ValidationException("El tiempo inicial debe estar entre 0 (sin reloj) y 86400 segundos");
        }
        if (increment < 0 || increment > 600) {
            throw new ValidationException("El incremento por jugada debe estar entre 0 y 600 segundos");
        }
        String cleanName = (roomName == null || roomName.isBlank())
                ? "Sala de " + creatorUsername.trim()
                : roomName.trim();

        String id = UUID.randomUUID().toString();
        String code = generateUniqueCode();
        Room room = Room.create(id, code, cleanName, Player.of(creatorUsername), initialTime, increment);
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
