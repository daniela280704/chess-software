package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.exceptions.RoomNotFoundException;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.core.model.Room;

public class GetRoomUseCase {

    private final RoomRepository repository;

    public GetRoomUseCase(RoomRepository repository) {
        this.repository = repository;
    }

    public Room execute(String roomIdOrCode) {
        return repository.findById(roomIdOrCode)
                .or(() -> repository.findByCode(roomIdOrCode == null ? "" : roomIdOrCode.trim().toUpperCase()))
                .orElseThrow(() -> new RoomNotFoundException(roomIdOrCode));
    }
}
