package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.exceptions.UserAlreadyExistsException;
import software.ulpgc.chess.backend.architecture.exceptions.ValidationException;
import software.ulpgc.chess.backend.architecture.model.UserAccount;
import software.ulpgc.chess.backend.architecture.ports.PasswordHasher;
import software.ulpgc.chess.backend.architecture.ports.TokenService;
import software.ulpgc.chess.backend.architecture.ports.UserRepository;

import java.time.Instant;
import java.util.Locale;

public class RegisterUserUseCase {

    public record AuthSession(String username, String token) {}

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final TokenService tokenService;

    public RegisterUserUseCase(UserRepository userRepository, PasswordHasher passwordHasher, TokenService tokenService) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.tokenService = tokenService;
    }

    public AuthSession execute(String rawUsername, String rawPassword) {
        return execute(rawUsername, rawPassword, null);
    }

    public AuthSession execute(String rawUsername, String rawPassword, String rawRecoveryWord) {
        if (rawUsername == null || rawUsername.isBlank()) {
            throw new ValidationException("El nombre de usuario es obligatorio");
        }
        String username = rawUsername.trim();
        if (username.length() < 3 || username.length() > 30) {
            throw new ValidationException("El nombre de usuario debe tener entre 3 y 30 caracteres");
        }
        if (rawPassword == null || rawPassword.length() < 4) {
            throw new ValidationException("La contraseña debe tener al menos 4 caracteres");
        }
        if (userRepository.findByUsername(username).isPresent()) {
            throw new UserAlreadyExistsException(username);
        }

        String salt = passwordHasher.generateSalt();
        String hash = passwordHasher.hash(rawPassword, salt);

        String recoverySalt = null;
        String recoveryHash = null;
        if (rawRecoveryWord != null && !rawRecoveryWord.isBlank()) {
            String normalizedRecovery = rawRecoveryWord.trim().toLowerCase(Locale.ROOT);
            if (normalizedRecovery.length() < 3) {
                throw new ValidationException("La palabra de recuperación debe tener al menos 3 caracteres");
            }
            recoverySalt = passwordHasher.generateSalt();
            recoveryHash = passwordHasher.hash(normalizedRecovery, recoverySalt);
        }

        userRepository.save(new UserAccount(username, hash, salt, recoveryHash, recoverySalt, Instant.now()));
        String token = tokenService.issueToken(username);
        return new AuthSession(username, token);
    }
}
