package software.ulpgc.chess.frontend.infrastructure.adapters.ui;

import software.ulpgc.chess.core.model.Board;
import software.ulpgc.chess.core.model.board.Piece;
import software.ulpgc.chess.core.model.board.Square;
import software.ulpgc.chess.frontend.architecture.model.FrontendModels.MoveView;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Componente visual de tablero 8x8 con renderizado vectorial Graphics2D (anti-aliasing)
 * independiente de fuentes del sistema operativo, resaltado de jugadas legales y
 * perspectiva automática según el color del jugador.
 */
public class BoardPanel extends JPanel {

    private static final Color LIGHT_SQUARE = new Color(240, 217, 181);
    private static final Color DARK_SQUARE = new Color(181, 136, 99);
    private static final Color LAST_MOVE_LIGHT = new Color(205, 210, 106);
    private static final Color LAST_MOVE_DARK = new Color(170, 162, 58);
    private static final Color SELECTED_SQUARE = new Color(100, 146, 84);
    private static final Color LEGAL_DOT = new Color(34, 48, 34, 110);
    private static final Color BORDER_BG = new Color(30, 35, 44);

    private Board board = Board.startingPosition();
    private Square selectedSquare;
    private List<Square> legalTargets = List.of();
    private MoveView lastMove;
    private boolean flipped = false;
    private boolean replayBanner = false;

    public BoardPanel(Consumer<Square> onSquareClicked) {
        setPreferredSize(new Dimension(540, 540));
        setMinimumSize(new Dimension(420, 420));
        setBackground(BORDER_BG);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                Square sq = pixelToSquare(e.getX(), e.getY());
                if (sq != null && onSquareClicked != null) {
                    onSquareClicked.accept(sq);
                }
            }
        });
    }

    public void updateState(Board board, Square selected, List<Square> legalTargets, MoveView lastMove, boolean flipped, boolean replayMode) {
        this.board = board != null ? board : Board.startingPosition();
        this.selectedSquare = selected;
        this.legalTargets = legalTargets != null ? legalTargets : List.of();
        this.lastMove = lastMove;
        this.flipped = flipped;
        this.replayBanner = replayMode;
        repaint();
    }

    private Square pixelToSquare(int x, int y) {
        int boardSize = Math.min(getWidth(), getHeight()) - 24;
        if (boardSize <= 0) return null;
        int offsetX = (getWidth() - boardSize) / 2;
        int offsetY = (getHeight() - boardSize) / 2;
        int tile = boardSize / 8;

        int col = (x - offsetX) / tile;
        int row = (y - offsetY) / tile;
        if (col < 0 || col > 7 || row < 0 || row > 7) return null;

        int fileIndex = flipped ? 7 - col : col;
        int rankIndex = flipped ? row : 7 - row;
        return Square.of(fileIndex, rankIndex);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int boardSize = (Math.min(getWidth(), getHeight()) - 24);
        int tile = Math.max(32, boardSize / 8);
        int actualSize = tile * 8;
        int offsetX = (getWidth() - actualSize) / 2;
        int offsetY = (getHeight() - actualSize) / 2;

        // Marco exterior
        g2.setColor(replayBanner ? new Color(56, 128, 214) : new Color(52, 60, 74));
        g2.fill(new RoundRectangle2D.Double(offsetX - 6, offsetY - 6, actualSize + 12, actualSize + 12, 10, 10));

        Font coordFont = new Font("SansSerif", Font.BOLD, Math.max(10, tile / 6));
        g2.setFont(coordFont);

        Square lastFrom = lastMove != null ? Square.of(lastMove.from()) : null;
        Square lastTo = lastMove != null ? Square.of(lastMove.to()) : null;

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                int fileIndex = flipped ? 7 - col : col;
                int rankIndex = flipped ? row : 7 - row;
                Square square = Square.of(fileIndex, rankIndex);

                boolean isLight = (fileIndex + rankIndex) % 2 != 0;
                Color tileColor = isLight ? LIGHT_SQUARE : DARK_SQUARE;

                if (square.equals(lastFrom) || square.equals(lastTo)) {
                    tileColor = isLight ? LAST_MOVE_LIGHT : LAST_MOVE_DARK;
                }
                if (square.equals(selectedSquare)) {
                    tileColor = SELECTED_SQUARE;
                }

                int sx = offsetX + col * tile;
                int sy = offsetY + row * tile;

                g2.setColor(tileColor);
                g2.fillRect(sx, sy, tile, tile);

                // Coordenadas en los bordes
                Color coordColor = isLight ? DARK_SQUARE : LIGHT_SQUARE;
                g2.setColor(coordColor);
                if (col == 0) {
                    g2.drawString(String.valueOf(square.rank().symbol()), sx + 4, sy + coordFont.getSize() + 2);
                }
                if (row == 7) {
                    String fileLabel = String.valueOf(square.file().symbol());
                    int w = g2.getFontMetrics().stringWidth(fileLabel);
                    g2.drawString(fileLabel, sx + tile - w - 4, sy + tile - 4);
                }

                // Indicadores de casillas legales
                Optional<Piece> pieceOpt = board.pieceAt(square);
                if (legalTargets.contains(square)) {
                    if (pieceOpt.isPresent()) {
                        g2.setColor(new Color(200, 50, 50, 150));
                        g2.setStroke(new BasicStroke(Math.max(3f, tile * 0.08f)));
                        g2.draw(new Ellipse2D.Double(sx + tile * 0.09, sy + tile * 0.09, tile * 0.82, tile * 0.82));
                    } else {
                        g2.setColor(LEGAL_DOT);
                        double r = tile * 0.28;
                        g2.fill(new Ellipse2D.Double(sx + (tile - r) / 2.0, sy + (tile - r) / 2.0, r, r));
                    }
                }

                // Dibujar pieza vectorial
                if (pieceOpt.isPresent()) {
                    drawVectorPiece(g2, pieceOpt.get(), sx, sy, tile);
                }
            }
        }

        if (replayBanner) {
            g2.setColor(new Color(30, 88, 170, 225));
            g2.fillRoundRect(offsetX + 10, offsetY + 10, 155, 26, 8, 8);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            g2.drawString("MODO REPLAY", offsetX + 28, offsetY + 27);
        }

        g2.dispose();
    }

    /**
     * Renderizado vectorial limpio y proporcional de cada pieza de ajedrez (0 dependencias de fuentes).
     */
    private void drawVectorPiece(Graphics2D g2, Piece piece, int sx, int sy, int tile) {
        double cx = sx + tile / 2.0;
        double cy = sy + tile / 2.0;
        double s = tile / 100.0; // escala normalizada sobre 100x100

        Color fill = piece.isWhite() ? new Color(252, 250, 244) : new Color(36, 40, 48);
        Color stroke = piece.isWhite() ? new Color(32, 34, 40) : new Color(225, 228, 236);
        Color detail = piece.isWhite() ? new Color(75, 78, 86) : new Color(180, 186, 198);

        // Sombra suave bajo la base
        g2.setColor(new Color(0, 0, 0, 50));
        g2.fill(new Ellipse2D.Double(sx + 20 * s, sy + 82 * s, 60 * s, 10 * s));

        g2.setStroke(new BasicStroke((float) Math.max(1.6, 2.5 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        if (piece.isPawn()) {
            Path2D body = new Path2D.Double();
            body.moveTo(sx + 26 * s, sy + 84 * s);
            body.lineTo(sx + 74 * s, sy + 84 * s);
            body.lineTo(sx + 68 * s, sy + 72 * s);
            body.curveTo(sx + 60 * s, sy + 64 * s, sx + 57 * s, sy + 52 * s, sx + 56 * s, sy + 44 * s);
            body.lineTo(sx + 44 * s, sy + 44 * s);
            body.curveTo(sx + 43 * s, sy + 52 * s, sx + 40 * s, sy + 64 * s, sx + 32 * s, sy + 72 * s);
            body.closePath();
            fillAndStroke(g2, body, fill, stroke);

            Ellipse2D head = new Ellipse2D.Double(cx - 14 * s, sy + 20 * s, 28 * s, 28 * s);
            fillAndStroke(g2, head, fill, stroke);
        } else if (piece.isRook()) {
            Path2D rook = new Path2D.Double();
            rook.moveTo(sx + 22 * s, sy + 84 * s);
            rook.lineTo(sx + 78 * s, sy + 84 * s);
            rook.lineTo(sx + 74 * s, sy + 72 * s);
            rook.lineTo(sx + 66 * s, sy + 66 * s);
            rook.lineTo(sx + 66 * s, sy + 36 * s);
            rook.lineTo(sx + 74 * s, sy + 30 * s);
            rook.lineTo(sx + 74 * s, sy + 18 * s);
            rook.lineTo(sx + 63 * s, sy + 18 * s);
            rook.lineTo(sx + 63 * s, sy + 26 * s);
            rook.lineTo(sx + 55 * s, sy + 26 * s);
            rook.lineTo(sx + 55 * s, sy + 18 * s);
            rook.lineTo(sx + 45 * s, sy + 18 * s);
            rook.lineTo(sx + 45 * s, sy + 26 * s);
            rook.lineTo(sx + 37 * s, sy + 26 * s);
            rook.lineTo(sx + 37 * s, sy + 18 * s);
            rook.lineTo(sx + 26 * s, sy + 18 * s);
            rook.lineTo(sx + 26 * s, sy + 30 * s);
            rook.lineTo(sx + 34 * s, sy + 36 * s);
            rook.lineTo(sx + 34 * s, sy + 66 * s);
            rook.lineTo(sx + 26 * s, sy + 72 * s);
            rook.closePath();
            fillAndStroke(g2, rook, fill, stroke);
            g2.setColor(detail);
            g2.drawLine((int) (sx + 34 * s), (int) (sy + 68 * s), (int) (sx + 66 * s), (int) (sy + 68 * s));
        } else if (piece.isKnight()) {
            Path2D knight = new Path2D.Double();
            knight.moveTo(sx + 22 * s, sy + 84 * s);
            knight.lineTo(sx + 78 * s, sy + 84 * s);
            knight.lineTo(sx + 75 * s, sy + 70 * s);
            knight.curveTo(sx + 76 * s, sy + 44 * s, sx + 68 * s, sy + 24 * s, sx + 50 * s, sy + 18 * s);
            knight.lineTo(sx + 44 * s, sy + 12 * s);
            knight.lineTo(sx + 40 * s, sy + 22 * s);
            knight.curveTo(sx + 28 * s, sy + 28 * s, sx + 22 * s, sy + 40 * s, sx + 22 * s, sy + 48 * s);
            knight.lineTo(sx + 32 * s, sy + 52 * s);
            knight.lineTo(sx + 48 * s, sy + 44 * s);
            knight.curveTo(sx + 44 * s, sy + 56 * s, sx + 32 * s, sy + 64 * s, sx + 26 * s, sy + 72 * s);
            knight.closePath();
            fillAndStroke(g2, knight, fill, stroke);
            g2.setColor(stroke);
            g2.fill(new Ellipse2D.Double(sx + 36 * s, sy + 30 * s, 6 * s, 6 * s));
        } else if (piece.isBishop()) {
            Path2D bishop = new Path2D.Double();
            bishop.moveTo(sx + 22 * s, sy + 84 * s);
            bishop.lineTo(sx + 78 * s, sy + 84 * s);
            bishop.lineTo(sx + 70 * s, sy + 72 * s);
            bishop.curveTo(sx + 68 * s, sy + 48 * s, sx + 64 * s, sy + 32 * s, cx, sy + 20 * s);
            bishop.curveTo(sx + 36 * s, sy + 32 * s, sx + 32 * s, sy + 48 * s, sx + 30 * s, sy + 72 * s);
            bishop.closePath();
            fillAndStroke(g2, bishop, fill, stroke);
            fillAndStroke(g2, new Ellipse2D.Double(cx - 6 * s, sy + 11 * s, 12 * s, 12 * s), fill, stroke);
            g2.setColor(detail);
            g2.drawLine((int) (sx + 42 * s), (int) (sy + 48 * s), (int) (sx + 58 * s), (int) (sy + 36 * s));
        } else if (piece.isQueen()) {
            Path2D queen = new Path2D.Double();
            queen.moveTo(sx + 22 * s, sy + 84 * s);
            queen.lineTo(sx + 78 * s, sy + 84 * s);
            queen.lineTo(sx + 74 * s, sy + 70 * s);
            queen.lineTo(sx + 82 * s, sy + 28 * s);
            queen.lineTo(sx + 64 * s, sy + 52 * s);
            queen.lineTo(sx + 62 * s, sy + 22 * s);
            queen.lineTo(cx, sy + 48 * s);
            queen.lineTo(sx + 38 * s, sy + 22 * s);
            queen.lineTo(sx + 36 * s, sy + 52 * s);
            queen.lineTo(sx + 18 * s, sy + 28 * s);
            queen.lineTo(sx + 26 * s, sy + 70 * s);
            queen.closePath();
            fillAndStroke(g2, queen, fill, stroke);
            double[] tipsX = {18, 38, 62, 82};
            double[] tipsY = {26, 20, 20, 26};
            for (int i = 0; i < tipsX.length; i++) {
                fillAndStroke(g2, new Ellipse2D.Double(sx + (tipsX[i] - 4.5) * s, sy + (tipsY[i] - 4.5) * s, 9 * s, 9 * s), fill, stroke);
            }
        } else if (piece.isKing()) {
            // Cruz superior
            g2.setColor(stroke);
            g2.setStroke(new BasicStroke((float) Math.max(2.5, 4.2 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine((int) cx, (int) (sy + 11 * s), (int) cx, (int) (sy + 28 * s));
            g2.drawLine((int) (cx - 8 * s), (int) (sy + 18 * s), (int) (cx + 8 * s), (int) (sy + 18 * s));

            g2.setStroke(new BasicStroke((float) Math.max(1.6, 2.5 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D king = new Path2D.Double();
            king.moveTo(sx + 22 * s, sy + 84 * s);
            king.lineTo(sx + 78 * s, sy + 84 * s);
            king.lineTo(sx + 73 * s, sy + 70 * s);
            king.curveTo(sx + 86 * s, sy + 50 * s, sx + 74 * s, sy + 28 * s, cx, sy + 32 * s);
            king.curveTo(sx + 26 * s, sy + 28 * s, sx + 14 * s, sy + 50 * s, sx + 27 * s, sy + 70 * s);
            king.closePath();
            fillAndStroke(g2, king, fill, stroke);
            g2.setColor(detail);
            g2.drawLine((int) (sx + 30 * s), (int) (sy + 72 * s), (int) (sx + 70 * s), (int) (sy + 72 * s));
        }
    }

    private void fillAndStroke(Graphics2D g2, java.awt.Shape shape, Color fill, Color stroke) {
        g2.setColor(fill);
        g2.fill(shape);
        g2.setColor(stroke);
        g2.draw(shape);
    }
}
