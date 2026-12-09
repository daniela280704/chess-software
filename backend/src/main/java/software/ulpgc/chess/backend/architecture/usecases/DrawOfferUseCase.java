package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.exceptions.InvalidMoveException;
import software.ulpgc.chess.backend.architecture.exceptions.RoomNotFoundException;
import software.ulpgc.chess.backend.architecture.exceptions.ValidationException;
import software.ulpgc.chess.backend.architecture.ports.RoomEventPublisher;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.core.model.GameStatus;
import software.ulpgc.chess.core.model.Room;

/**
 * Gestiona ofertas, aceptaciones y rechazos de tablas por acuerdo mutuo.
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
            throw new ValidationException("Debe indicarse el jugador que ofrece tablas");
        }
        Room room = repository.findById(roomId)
                .orElseThrow(() -> new RoomNotFoundException(roomId));

        if (!room.game().status().isActive()) {
            throw new InvalidMoveException("Solo se pueden ofrecer tablas en una partida en curso");
        }
        String actor = username.trim();
        if (room.colorOf(actor).isEmpty()) {
            throw new InvalidMoveException("Solo los jugadores activos pueden ofrecer tablas");
        }

        String existingOffer = room.game().drawOfferedBy();
        if (existingOffer != null && existingOffer.equalsIgnoreCase(actor)) {
            return room;
        }
        // Si el rival ya había ofrecido tablas, ofrecer también equivale a aceptar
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
            throw new ValidationException("Debe indicarse el jugador que responde a la oferta de tablas");
        }
        Room room = repository.findById(roomId)
                .orElseThrow(() -> new RoomNotFoundException(roomId));

        if (!room.game().status().isActive()) {
            throw new InvalidMoveException("La partida ya ha finalizado");
        }
        String actor = username.trim();
        if (room.colorOf(actor).isEmpty()) {
            throw new InvalidMoveException("Solo los jugadores activos pueden responder a una oferta de tablas");
        }

        String offeredBy = room.game().drawOfferedBy();
        if (offeredBy == null) {
            throw new InvalidMoveException("No hay ninguna oferta de tablas pendiente");
        }
        if (offeredBy.equalsIgnoreCase(actor)) {
            throw new InvalidMoveException("No puedes responder a tu propia oferta de tablas");
        }

        room.game().clearDrawOffer();
        if (accept) {
            room.game().setStatus(GameStatus.DRAW);
            room.game().setWinner(null);
            room.game().setResultReason("Tablas por acuerdo mutuo");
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
