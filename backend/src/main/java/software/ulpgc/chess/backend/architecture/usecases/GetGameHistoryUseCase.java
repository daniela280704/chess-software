package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.exceptions.RoomNotFoundException;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.core.domain.MaterialEvaluator;
import software.ulpgc.chess.core.model.Move;
import software.ulpgc.chess.core.model.Position;
import software.ulpgc.chess.core.model.Room;

import java.util.ArrayList;
import java.util.List;

/**
 * Reconstruye el histórico completo de la partida recorriendo {@code room.game()}
 * mediante el Patrón Iterator ({@link Iterable}) y calcula el balance material
 * en cada jugada para alimentar el modo Replay interactivo.
 */
public class GetGameHistoryUseCase {

    public record ReplayStep(
            int ply,
            Move move,
            Position position,
            MaterialEvaluator.MaterialSummary material
    ) {
    }

    public record GameHistory(Room room, List<ReplayStep> steps) {
    }

    private final RoomRepository repository;

    public GetGameHistoryUseCase(RoomRepository repository) {
        this.repository = repository;
    }

    public GameHistory execute(String roomId) {
        Room room = repository.findById(roomId)
                .orElseThrow(() -> new RoomNotFoundException(roomId));

        List<Move> moves = room.game().moves();
        List<ReplayStep> steps = new ArrayList<>();

        int ply = 0;
        for (Position pos : room.game()) {
            Move move = ply == 0 ? null : moves.get(ply - 1);
            MaterialEvaluator.MaterialSummary material = MaterialEvaluator.evaluate(pos.board());
            steps.add(new ReplayStep(ply, move, pos, material));
            ply++;
        }

        return new GameHistory(room, List.copyOf(steps));
    }
}
