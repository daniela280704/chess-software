package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.ports.RoomEventPublisher;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.core.model.Player;
import software.ulpgc.chess.core.model.Room;
import software.ulpgc.chess.core.model.board.Color;

import java.time.Instant;
import java.util.Optional;

/**
 * Checks for flag falls (time expiration) in active games with a clock
 * and automatically ends the game awarding victory to the opponent.
 */
public class CheckGameClockUseCase {

    private final RoomRepository repository;
    private final RoomEventPublisher publisher;

    public CheckGameClockUseCase(RoomRepository repository, RoomEventPublisher publisher) {
        this.repository = repository;
        this.publisher = publisher;
    }

    public boolean checkRoom(Room room, Instant now) {
        if (room == null || !room.game().status().isActive() || !room.game().hasClock()) {
            return false;
        }
        Color sideToMove = room.game().currentPosition().sideToMove();
        if (!room.game().isTimedOut(sideToMove, now)) {
            return false;
        }
        String winner = room.playerOf(sideToMove.opposite())
                .map(Player::username)
                .orElse(null);
        room.game().markTimedOut(sideToMove, winner, now);
        room.touch();
        repository.save(room);
        publisher.publish("GAME_TIMEOUT", room);
        return true;
    }

    public Optional<Room> checkById(String roomId) {
        Optional<Room> found = repository.findById(roomId);
        found.ifPresent(room -> checkRoom(room, Instant.now()));
        return found;
    }

    public int checkAllActiveRooms() {
        Instant now = Instant.now();
        int timedOutCount = 0;
        for (Room room : repository.findAll()) {
            if (checkRoom(room, now)) {
                timedOutCount++;
            }
        }
        return timedOutCount;
    }
}
