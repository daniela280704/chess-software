package software.ulpgc.chess.core.domain;

import software.ulpgc.chess.core.domain.rules.KingSafetyRule;
import software.ulpgc.chess.core.domain.rules.PathClearRule;
import software.ulpgc.chess.core.domain.rules.PieceMovementRule;
import software.ulpgc.chess.core.domain.rules.TargetSquareRule;
import software.ulpgc.chess.core.domain.rules.TurnRule;
import software.ulpgc.chess.core.model.GameStatus;
import software.ulpgc.chess.core.model.Move;
import software.ulpgc.chess.core.model.Position;
import software.ulpgc.chess.core.model.board.Color;
import software.ulpgc.chess.core.model.board.File;
import software.ulpgc.chess.core.model.board.Rank;
import software.ulpgc.chess.core.model.board.Square;

import java.util.Arrays;
import java.util.List;

/**
 * Valida movimientos de ajedrez aplicando una cadena composable de {@link Rule}
 * (Principios SRP, OCP y Composición sobre Herencia).
 */
public class MoveValidator {

    private final List<Rule> rules;

    private MoveValidator(List<Rule> rules) {
        this.rules = List.copyOf(rules);
    }

    /**
     * Static Factory Method (Patrón Creacional) que construye el validador estándar
     * con todas las reglas del ajedrez implementadas.
     */
    public static MoveValidator standard() {
        return new MoveValidator(List.of(
                new TurnRule(),
                new TargetSquareRule(),
                new PieceMovementRule(),
                new PathClearRule(),
                new KingSafetyRule()
        ));
    }

    public static MoveValidator withRules(List<Rule> customRules) {
        return new MoveValidator(customRules);
    }

    public ValidationResult validate(Position position, Move move) {
        for (Rule rule : rules) {
            ValidationResult result = rule.check(position, move);
            if (!result.valid()) {
                return result;
            }
        }
        return ValidationResult.ok();
    }

    public List<Square> legalTargetsFrom(Position position, Square from) {
        return allSquares().stream()
                .filter(to -> validate(position, Move.of(from, to)).valid())
                .toList();
    }

    public boolean hasAnyLegalMove(Position position) {
        Color side = position.sideToMove();
        return position.board().pieces().entrySet().stream()
                .filter(entry -> entry.getValue().color() == side)
                .anyMatch(entry -> !legalTargetsFrom(position, entry.getKey()).isEmpty());
    }

    public GameStatus evaluateStatus(Position position) {
        Color sideToMove = position.sideToMove();
        boolean inCheck = CheckDetector.isInCheck(position, sideToMove);
        boolean hasMoves = hasAnyLegalMove(position);
        if (!hasMoves) {
            return inCheck ? GameStatus.CHECKMATE : GameStatus.STALEMATE;
        }
        return inCheck ? GameStatus.CHECK : GameStatus.IN_PROGRESS;
    }

    public GameStatus evaluateGameStatus(software.ulpgc.chess.core.model.Game game) {
        GameStatus base = evaluateStatus(game.currentPosition());
        if (base == GameStatus.CHECKMATE || base == GameStatus.STALEMATE) {
            return base;
        }
        if (DrawDetector.detectDrawReason(game).isPresent()) {
            return GameStatus.DRAW;
        }
        return base;
    }

    private static List<Square> allSquares() {
        return Arrays.stream(File.values())
                .flatMap(file -> Arrays.stream(Rank.values()).map(rank -> Square.of(file, rank)))
                .toList();
    }
}
