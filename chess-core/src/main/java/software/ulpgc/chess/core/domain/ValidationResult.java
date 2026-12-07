package software.ulpgc.chess.core.domain;

import java.util.Optional;

public record ValidationResult(boolean valid, String reason) {

    public static ValidationResult ok() {
        return new ValidationResult(true, null);
    }

    public static ValidationResult invalid(String reason) {
        return new ValidationResult(false, reason);
    }

    public Optional<String> error() {
        return Optional.ofNullable(reason);
    }
}
