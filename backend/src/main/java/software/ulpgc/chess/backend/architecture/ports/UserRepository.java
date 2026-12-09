package software.ulpgc.chess.backend.architecture.ports;

import software.ulpgc.chess.backend.architecture.model.UserAccount;

import java.util.List;
import java.util.Optional;

public interface UserRepository {

    void save(UserAccount account);

    Optional<UserAccount> findByUsername(String username);

    List<UserAccount> findAll();
}
