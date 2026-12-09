package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.exceptions.InvalidMoveException;
import software.ulpgc.chess.backend.architecture.exceptions.RoomNotFoundException;
import software.ulpgc.chess.backend.architecture.exceptions.ValidationException;
import software.ulpgc.chess.backend.architecture.ports.RoomEventPublisher;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.core.model.GameStatus;
import software.ulpgc.chess.core.model.Player;
import software.ulpgc.chess.core.model.Room;
import software.ulpgc.chess.core.model.board.Color;

import java.util.Optional;

public class ResignGameUseCase {

    private final RoomRepository repository;
    private final RoomEventPublisher publisher;

    public ResignGameUseCase(RoomRepository repository, RoomEventPublisher publisher) {
        this.repository = repository;
        this.publisher = publisher;
    }

    public Room execute(String roomId, String username) {
        if (username == null || username.isBlank()) {
            throw new ValidationException("Debe indicarse el jugador que se rinde");
        }
        Room room = repository.findById(roomId)
                .orElseThrow(() -> new RoomNotFoundException(roomId));

        if (room.game().status().isFinished()) {
            throw new InvalidMoveException("La partida ya ha finalizado");
        }

        Optional<Color> resigningColor = room.colorOf(username.trim());
        if (resigningColor.isEmpty()) {
            throw new InvalidMoveException("Solo los jugadores activos pueden rendirse");
        }

        String winner = room.playerOf(resigningColor.get().opposite())
                .map(Player::username)
                .orElse(null);

        room.game().clearDrawOffer();
        room.game().setStatus(GameStatus.RESIGNED);
        room.game().setWinner(winner);
        room.game().setResultReason("Rendición de " + username.trim());
        room.touch();

        repository.save(room);
        publisher.publish("GAME_RESIGNED", room);
        return room;
    }
}
