package software.ulpgc.chess.frontend.architecture.ports;

import software.ulpgc.chess.core.model.board.Color;

/**
 * Functional port to prompt the user for the pawn promotion piece (Q, R, B, N)
 * without coupling the use-case controller to Swing or another graphics library.
 */
@FunctionalInterface
public interface PromotionChooser {

    /**
     * @param color Color of the promoting pawn.
     * @return Piece code ("Q", "R", "B", "N") or {@code null} if the user cancels.
     */
    String choosePromotion(Color color);
}
