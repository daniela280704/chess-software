package software.ulpgc.chess.frontend.architecture.ports;

import software.ulpgc.chess.core.model.board.Color;

/**
 * Puerto funcional para solicitar al usuario la pieza de coronación (Q, R, B, N)
 * sin acoplar el controlador de casos de uso a Swing u otra librería gráfica.
 */
@FunctionalInterface
public interface PromotionChooser {

    /**
     * @param color Color del peón que corona.
     * @return Código de pieza ("Q", "R", "B", "N") o {@code null} si el usuario cancela.
     */
    String choosePromotion(Color color);
}
