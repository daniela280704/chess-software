package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.exceptions.UnauthorizedException;
import software.ulpgc.chess.backend.architecture.exceptions.ValidationException;
import software.ulpgc.chess.backend.architecture.model.UserAccount;
import software.ulpgc.chess.backend.architecture.ports.PasswordHasher;
import software.ulpgc.chess.backend.architecture.ports.TokenService;
import software.ulpgc.chess.backend.architecture.ports.UserRepository;

import java.util.Locale;

/**
 * Permite restablecer la contraseña de una cuenta registrada verificando
 * su palabra clave de recuperación (almacenada como hash PBKDF2 + salt).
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
            throw new ValidationException("Debes indicar tu nombre de usuario");
        }
        if (rawRecoveryWord == null || rawRecoveryWord.isBlank()) {
            throw new ValidationException("Debes introducir tu palabra de recuperación");
        }
        if (newPassword == null || newPassword.length() < 4) {
            throw new ValidationException("La nueva contraseña debe tener al menos 4 caracteres");
        }

        String username = rawUsername.trim();
        UserAccount account = userRepository.findByUsername(username)
                .orElseThrow(() -> new UnauthorizedException("Usuario o palabra de recuperación incorrectos"));

        if (!account.hasRecoveryConfigured()) {
            throw new ValidationException("Esta cuenta no tiene configurada una palabra de recuperación");
        }

        String normalizedRecovery = rawRecoveryWord.trim().toLowerCase(Locale.ROOT);
        if (!passwordHasher.verify(normalizedRecovery, account.recoverySalt(), account.recoveryHash())) {
            throw new UnauthorizedException("Usuario o palabra de recuperación incorrectos");
        }

        String newSalt = passwordHasher.generateSalt();
        String newHash = passwordHasher.hash(newPassword, newSalt);
        userRepository.save(account.withNewPassword(newHash, newSalt));

        String token = tokenService.issueToken(account.username());
        return new RegisterUserUseCase.AuthSession(account.username(), token);
    }
}
