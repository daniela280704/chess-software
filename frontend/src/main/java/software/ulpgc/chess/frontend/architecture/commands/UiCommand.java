package software.ulpgc.chess.frontend.architecture.commands;

/**
 * Command pattern: encapsulates user-initiated actions from the View
 * while adhering to the Open/Closed Principle (OCP).
 */
@FunctionalInterface
public interface UiCommand {
    void execute();
}
