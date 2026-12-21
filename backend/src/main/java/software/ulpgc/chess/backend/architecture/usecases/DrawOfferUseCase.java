package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.exceptions.InvalidMoveException;
import software.ulpgc.chess.backend.architecture.exceptions.RoomNotFoundException;
import software.ulpgc.chess.backend.architecture.exceptions.ValidationException;
import software.ulpgc.chess.backend.architecture.ports.RoomEventPublisher;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.core.model.GameStatus;
import software.ulpgc.chess.core.model.Room;

/**
 * Handles draw offers, acceptances, and declines by mutual agreement.
 */
public class DrawOfferUseCase {

    private final RoomRepository repository;
    private final RoomEventPublisher publisher;

    public DrawOfferUseCase(RoomRepository repository, RoomEventPublisher publisher) {
        this.repository = repository;
        this.publisher = publisher;
    }

    public Room offer(String roomId, String username) {
        if (username == null || username.isBlank()) {
            throw new ValidationException("The player offering a draw must be specified");
        }
        Room room = repository.findById(roomId)
                .orElseThrow(() -> new RoomNotFoundException(roomId));

        if (!room.game().status().isActive()) {
            throw new InvalidMoveException("Draws can only be offered in an active game");
        }
        String actor = username.trim();
        if (room.colorOf(actor).isEmpty()) {
            throw new InvalidMoveException("Only active players can offer a draw");
        }

        String existingOffer = room.game().drawOfferedBy();
        if (existingOffer != null && existingOffer.equalsIgnoreCase(actor)) {
            return room;
        }
        // If the opponent already offered a draw, offering a draw counts as accepting it
        if (existingOffer != null && !existingOffer.equalsIgnoreCase(actor)) {
            return respond(roomId, actor, true);
        }

        room.game().offerDraw(actor);
        room.touch();
        repository.save(room);
        publisher.publish("DRAW_OFFERED", room);
        return room;
    }

    public Room respond(String roomId, String username, boolean accept) {
        if (username == null || username.isBlank()) {
            throw new ValidationException("The player responding to the draw offer must be specified");
        }
        Room room = repository.findById(roomId)
                .orElseThrow(() -> new RoomNotFoundException(roomId));

        if (!room.game().status().isActive()) {
            throw new InvalidMoveException("The game has already ended");
        }
        String actor = username.trim();
        if (room.colorOf(actor).isEmpty()) {
            throw new InvalidMoveException("Only active players can respond to a draw offer");
        }

        String offeredBy = room.game().drawOfferedBy();
        if (offeredBy == null) {
            throw new InvalidMoveException("There is no pending draw offer");
        }
        if (offeredBy.equalsIgnoreCase(actor)) {
            throw new InvalidMoveException("You cannot respond to your own draw offer");
        }

        room.game().clearDrawOffer();
        if (accept) {
            room.game().setStatus(GameStatus.DRAW);
            room.game().setWinner(null);
            room.game().setResultReason("Draw by mutual agreement");
            room.touch();
            repository.save(room);
            publisher.publish("DRAW_ACCEPTED", room);
        } else {
            room.touch();
            repository.save(room);
            publisher.publish("DRAW_DECLINED", room);
        }
        return room;
    }
}
