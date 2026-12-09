package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.exceptions.RoomNotFoundException;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.core.model.Room;

import java.time.Instant;

public class GetRoomUseCase {

    private final RoomRepository repository;
    private final CheckGameClockUseCase clockUseCase;

    public GetRoomUseCase(RoomRepository repository) {
        this(repository, null);
    }

    public GetRoomUseCase(RoomRepository repository, CheckGameClockUseCase clockUseCase) {
        this.repository = repository;
        this.clockUseCase = clockUseCase;
    }

    public Room execute(String roomIdOrCode) {
        Room room = repository.findById(roomIdOrCode)
                .or(() -> repository.findByCode(roomIdOrCode == null ? "" : roomIdOrCode.trim().toUpperCase()))
                .orElseThrow(() -> new RoomNotFoundException(roomIdOrCode));
        if (clockUseCase != null) {
            clockUseCase.checkRoom(room, Instant.now());
        }
        return room;
    }
}
