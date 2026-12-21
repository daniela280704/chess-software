package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.exceptions.UnauthorizedException;
import software.ulpgc.chess.backend.architecture.exceptions.ValidationException;
import software.ulpgc.chess.backend.architecture.model.UserAccount;
import software.ulpgc.chess.backend.architecture.ports.PasswordHasher;
import software.ulpgc.chess.backend.architecture.ports.TokenService;
import software.ulpgc.chess.backend.architecture.ports.UserRepository;

import java.util.Locale;

/**
 * Allows resetting the password of a registered account by verifying
 * its recovery keyword (stored as a PBKDF2 hash + salt).
 */
public class ResetPasswordUseCase {

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final TokenService tokenService;

    public ResetPasswordUseCase(UserRepository userRepository, PasswordHasher passwordHasher, TokenService tokenService) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.tokenService = tokenService;
    }

    public RegisterUserUseCase.AuthSession execute(String rawUsername, String rawRecoveryWord, String newPassword) {
        if (rawUsername == null || rawUsername.isBlank()) {
            throw new ValidationException("Username is required");
        }
        if (rawRecoveryWord == null || rawRecoveryWord.isBlank()) {
            throw new ValidationException("Recovery word is required");
        }
        if (newPassword == null || newPassword.length() < 4) {
            throw new ValidationException("New password must be at least 4 characters long");
        }

        String username = rawUsername.trim();
        UserAccount account = userRepository.findByUsername(username)
                .orElseThrow(() -> new UnauthorizedException("Invalid username or recovery word"));

        if (!account.hasRecoveryConfigured()) {
            throw new ValidationException("This account does not have a recovery word configured");
        }

        String normalizedRecovery = rawRecoveryWord.trim().toLowerCase(Locale.ROOT);
        if (!passwordHasher.verify(normalizedRecovery, account.recoverySalt(), account.recoveryHash())) {
            throw new UnauthorizedException("Invalid username or recovery word");
        }

        String newSalt = passwordHasher.generateSalt();
        String newHash = passwordHasher.hash(newPassword, newSalt);
        userRepository.save(account.withNewPassword(newHash, newSalt));

        String token = tokenService.issueToken(account.username());
        return new RegisterUserUseCase.AuthSession(account.username(), token);
    }
}
