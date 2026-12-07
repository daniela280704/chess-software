package software.ulpgc.chess.frontend.architecture.commands;

/**
 * Patrón Command (Tema 11): encapsula acciones iniciadas por el usuario en la Vista
 * cumpliendo el Principio Abierto/Cerrado (OCP).
 */
@FunctionalInterface
public interface UiCommand {
    void execute();
}
