package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.exceptions.RoomFullException;
import software.ulpgc.chess.backend.architecture.exceptions.RoomNotFoundException;
import software.ulpgc.chess.backend.architecture.exceptions.ValidationException;
import software.ulpgc.chess.backend.architecture.ports.RoomEventPublisher;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.core.model.Player;
import software.ulpgc.chess.core.model.Room;

public class JoinRoomUseCase {

    private final RoomRepository repository;
    private final RoomEventPublisher publisher;

    public JoinRoomUseCase(RoomRepository repository, RoomEventPublisher publisher) {
        this.repository = repository;
        this.publisher = publisher;
    }

    public Room execute(String roomIdOrCode, String username, boolean asSpectator) {
        if (roomIdOrCode == null || roomIdOrCode.isBlank()) {
            throw new ValidationException("Room id or code is required");
        }
        if (username == null || username.isBlank()) {
            throw new ValidationException("Username is required to join a room");
        }

        String key = roomIdOrCode.trim();
        Room room = repository.findById(key)
                .or(() -> repository.findByCode(key.toUpperCase()))
                .orElseThrow(() -> new RoomNotFoundException(key));

        Player joining = Player.of(username);

        // Idempotent reconnection for an already assigned player
        if (room.colorOf(joining.username()).isPresent()) {
            return room;
        }

        if (asSpectator) {
            room.addSpectator(joining);
            repository.save(room);
            publisher.publish("SPECTATOR_JOINED", room);
            return room;
        }

        if (room.isFull()) {
            throw new RoomFullException(room.code());
        }

        room.assignBlackPlayer(joining);
        repository.save(room);
        publisher.publish("PLAYER_JOINED", room);
        return room;
    }
}
