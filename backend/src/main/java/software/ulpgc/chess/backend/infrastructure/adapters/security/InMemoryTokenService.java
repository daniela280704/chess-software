package software.ulpgc.chess.backend.infrastructure.adapters.security;

import software.ulpgc.chess.backend.architecture.ports.TokenService;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Adaptador de tokens de sesión aleatorios en memoria (Bearer tokens de 256 bits).
 */
public class InMemoryTokenService implements TokenService {

    private final SecureRandom random = new SecureRandom();
    private final Map<String, String> tokenToUser = new ConcurrentHashMap<>();

    @Override
    public String issueToken(String username) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokenToUser.put(token, username);
        return token;
    }

    @Override
    public Optional<String> resolveUsername(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(tokenToUser.get(token.trim()));
    }

    @Override
    public void revoke(String token) {
        if (token != null) {
            tokenToUser.remove(token.trim());
        }
    }
}
