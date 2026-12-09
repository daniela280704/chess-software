package software.ulpgc.chess.backend.architecture.ports;

import java.util.Optional;

public interface TokenService {

    String issueToken(String username);

    Optional<String> resolveUsername(String token);

    void revoke(String token);
}
