package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.exceptions.InvalidMoveException;
import software.ulpgc.chess.backend.architecture.exceptions.RoomNotFoundException;
import software.ulpgc.chess.backend.architecture.exceptions.ValidationException;
import software.ulpgc.chess.backend.architecture.ports.RoomEventPublisher;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.core.domain.DrawDetector;
import software.ulpgc.chess.core.domain.MoveValidator;
import software.ulpgc.chess.core.domain.ValidationResult;
import software.ulpgc.chess.core.model.GameStatus;
import software.ulpgc.chess.core.model.Move;
import software.ulpgc.chess.core.model.Player;
import software.ulpgc.chess.core.model.Position;
import software.ulpgc.chess.core.model.Room;
import software.ulpgc.chess.core.model.board.Color;
import software.ulpgc.chess.core.model.board.Piece;
import software.ulpgc.chess.core.model.board.Square;

import java.time.Instant;
import java.util.Optional;

public class MakeMoveUseCase {

    private final RoomRepository repository;
    private final RoomEventPublisher publisher;
    private final MoveValidator validator;

    public MakeMoveUseCase(RoomRepository repository, RoomEventPublisher publisher, MoveValidator validator) {
        this.repository = repository;
        this.publisher = publisher;
        this.validator = validator;
    }

    public Room execute(String roomId, String username, String fromRaw, String toRaw, String promotionRaw) {
        if (username == null || username.isBlank() || fromRaw == null || toRaw == null) {
            throw new ValidationException("Faltan datos obligatorios para el movimiento (player, from, to)");
        }

        Room room = repository.findById(roomId)
                .orElseThrow(() -> new RoomNotFoundException(roomId));

        if (room.game().status() == GameStatus.WAITING || !room.isFull()) {
            throw new InvalidMoveException("La partida aún espera a que se una un segundo jugador");
        }
        if (room.game().status().isFinished()) {
            throw new InvalidMoveException("La partida ya ha finalizado (" + room.game().status() + ")");
        }

        Position current = room.game().currentPosition();
        Color expectedColor = current.sideToMove();
        Optional<Color> playerColor = room.colorOf(username.trim());
        if (playerColor.isEmpty()) {
            throw new InvalidMoveException("El usuario '" + username + "' no es jugador activo de esta sala");
        }
        if (playerColor.get() != expectedColor) {
            throw new InvalidMoveException("No es tu turno. Turno actual: " + expectedColor);
        }

        Square from;
        Square to;
        try {
            from = Square.of(fromRaw.trim().toLowerCase());
            to = Square.of(toRaw.trim().toLowerCase());
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Coordenadas inválidas: " + e.getMessage());
        }

        Piece promotion = parsePromotion(promotionRaw, expectedColor);
        Move candidate = new Move(from, to, promotion, username.trim(), null, Instant.now());

        ValidationResult result = validator.validate(current, candidate);
        if (!result.valid()) {
            throw new InvalidMoveException(result.reason());
        }

        Instant now = Instant.now();
        if (room.game().consumeTurnTime(expectedColor, now)) {
            String winner = room.playerOf(expectedColor.opposite())
                    .map(Player::username)
                    .orElse(null);
            room.game().markTimedOut(expectedColor, winner, now);
            room.touch();
            repository.save(room);
            publisher.publish("GAME_TIMEOUT", room);
            throw new InvalidMoveException("Tu tiempo se ha agotado (caída de bandera)");
        }

        Position nextPosition = current.apply(candidate);
        GameStatus nextStatus = validator.evaluateStatus(nextPosition);
        String notation = buildNotation(current, candidate, nextStatus);
        Move recorded = new Move(from, to, promotion, username.trim(), notation, now);

        room.game().appendMove(recorded);
        room.game().clearDrawOffer();

        if (nextStatus == GameStatus.CHECKMATE) {
            room.game().setStatus(GameStatus.CHECKMATE);
            room.game().setWinner(username.trim());
            room.game().setResultReason("Jaque mate");
        } else if (nextStatus == GameStatus.STALEMATE) {
            room.game().setStatus(GameStatus.STALEMATE);
            room.game().setWinner(null);
            room.game().setResultReason("Tablas por ahogado");
        } else {
            Optional<String> drawReason = DrawDetector.detectDrawReason(room.game());
            if (drawReason.isPresent()) {
                room.game().setStatus(GameStatus.DRAW);
                room.game().setWinner(null);
                room.game().setResultReason(drawReason.get());
            } else {
                room.game().setStatus(nextStatus);
            }
        }
        room.touch();

        repository.save(room);
        publisher.publish("MOVE_PLAYED", room);
        return room;
    }

    private Piece parsePromotion(String promotionRaw, Color color) {
        if (promotionRaw == null || promotionRaw.isBlank()) {
            return null;
        }
        try {
            return Piece.of(color, promotionRaw.trim().charAt(0));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Pieza de coronación inválida: " + promotionRaw);
        }
    }

    private String buildNotation(Position before, Move move, GameStatus statusAfter) {
        Piece piece = before.board().pieceAt(move.from()).orElse(null);
        boolean isCapture = before.board().pieceAt(move.to()).isPresent()
                || (piece != null && piece.isPawn() && move.to().equals(before.state().enPassantTarget()));

        String base;
        if (piece != null && piece.isKing() && Math.abs(move.to().fileIndex() - move.from().fileIndex()) == 2) {
            base = move.to().fileIndex() > move.from().fileIndex() ? "O-O" : "O-O-O";
        } else {
            String prefix = (piece == null || piece.isPawn()) ? "" : String.valueOf(Character.toUpperCase(piece.symbol()));
            base = prefix + move.from().value() + (isCapture ? "x" : "-") + move.to().value();
            if (piece != null && piece.isPawn() && move.to().isLastRank()) {
                char promoChar = move.promotion() != null ? Character.toUpperCase(move.promotion().symbol()) : 'Q';
                base += "=" + promoChar;
            }
        }
        if (statusAfter == GameStatus.CHECKMATE) return base + "#";
        if (statusAfter == GameStatus.CHECK) return base + "+";
        return base;
    }
}
