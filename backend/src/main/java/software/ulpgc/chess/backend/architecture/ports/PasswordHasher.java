package software.ulpgc.chess.backend.architecture.ports;

public interface PasswordHasher {

    String generateSalt();

    String hash(String rawPassword, String salt);

    boolean verify(String rawPassword, String salt, String expectedHash);
}
