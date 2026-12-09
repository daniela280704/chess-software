package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.exceptions.UnauthorizedException;
import software.ulpgc.chess.backend.architecture.exceptions.ValidationException;
import software.ulpgc.chess.backend.architecture.model.UserAccount;
import software.ulpgc.chess.backend.architecture.ports.PasswordHasher;
import software.ulpgc.chess.backend.architecture.ports.TokenService;
import software.ulpgc.chess.backend.architecture.ports.UserRepository;

public class LoginUserUseCase {

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final TokenService tokenService;

    public LoginUserUseCase(UserRepository userRepository, PasswordHasher passwordHasher, TokenService tokenService) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.tokenService = tokenService;
    }

    public RegisterUserUseCase.AuthSession execute(String rawUsername, String rawPassword) {
        if (rawUsername == null || rawUsername.isBlank() || rawPassword == null || rawPassword.isBlank()) {
            throw new ValidationException("Debe indicar usuario y contraseña");
        }
        String username = rawUsername.trim();
        UserAccount account = userRepository.findByUsername(username)
                .orElseThrow(() -> new UnauthorizedException("Usuario o contraseña incorrectos"));

        if (!passwordHasher.verify(rawPassword, account.salt(), account.passwordHash())) {
            throw new UnauthorizedException("Usuario o contraseña incorrectos");
        }

        String token = tokenService.issueToken(account.username());
        return new RegisterUserUseCase.AuthSession(account.username(), token);
    }
}
