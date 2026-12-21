package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.ports.RoomEventPublisher;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.core.model.GameStatus;
import software.ulpgc.chess.core.model.Player;
import software.ulpgc.chess.core.model.Room;
import software.ulpgc.chess.core.model.board.Color;

import java.util.Optional;

/**
 * Declares an automatic victory by abandonment when an active player remains
 * disconnected beyond the configured grace period.
 */
public class AbandonGameUseCase {

    private final RoomRepository repository;
    private final RoomEventPublisher publisher;

    public AbandonGameUseCase(RoomRepository repository, RoomEventPublisher publisher) {
        this.repository = repository;
        this.publisher = publisher;
    }

    public Optional<Room> execute(String roomId, String disconnectedUsername) {
        if (roomId == null || disconnectedUsername == null || disconnectedUsername.isBlank()) {
            return Optional.empty();
        }
        Optional<Room> found = repository.findById(roomId);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        Room room = found.get();
        if (!room.game().status().isActive()) {
            return Optional.empty();
        }
        Optional<Color> disconnectedColor = room.colorOf(disconnectedUsername.trim());
        if (disconnectedColor.isEmpty()) {
            // A disconnected spectator never triggers game abandonment
            return Optional.empty();
        }

        String winner = room.playerOf(disconnectedColor.get().opposite())
                .map(Player::username)
                .orElse(null);

        room.game().clearDrawOffer();
        room.game().setStatus(GameStatus.ABANDONED);
        room.game().setWinner(winner);
        room.game().setResultReason("Victory by abandonment (prolonged disconnection by " + disconnectedUsername.trim() + ")");
        room.touch();

        repository.save(room);
        publisher.publish("GAME_ABANDONED", room);
        return Optional.of(room);
    }
}
