package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.core.model.Room;

import java.util.Comparator;
import java.util.List;

public class ListRoomsUseCase {

    private final RoomRepository repository;

    public ListRoomsUseCase(RoomRepository repository) {
        this.repository = repository;
    }

    public List<Room> execute() {
        return repository.findAll().stream()
                .sorted(Comparator.comparing(Room::updatedAt).reversed())
                .toList();
    }
}
