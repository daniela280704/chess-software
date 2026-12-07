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
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Tablero 8x8 moderno y adaptable con esquinas redondeadas, sombra difusa,
 * paleta de madera cálida (Arce & Nogal) y piezas vectoriales nítidas.
 */
public class BoardPanel extends JPanel {

    private static final Color LEGAL_DOT = new Color(43, 36, 29, 85);
    private static final Color CAPTURE_RING = new Color(186, 74, 86, 185);

    private Board board = Board.startingPosition();
    private Square selectedSquare;
    private List<Square> legalTargets = List.of();
    private MoveView lastMove;
    private boolean flipped = false;
    private boolean replayBanner = false;

    public BoardPanel(Consumer<Square> onSquareClicked) {
        setPreferredSize(new Dimension(520, 520));
        setMinimumSize(new Dimension(240, 240));
        setOpaque(false);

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
        int available = Math.min(getWidth(), getHeight()) - 28;
        if (available <= 0) return null;
        int tile = Math.max(24, available / 8);
        int actualSize = tile * 8;
        int offsetX = (getWidth() - actualSize) / 2;
        int offsetY = (getHeight() - actualSize) / 2;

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

        int available = Math.min(getWidth(), getHeight()) - 28;
        int tile = Math.max(24, available / 8);
        int actualSize = tile * 8;
        int offsetX = (getWidth() - actualSize) / 2;
        int offsetY = (getHeight() - actualSize) / 2;

        // Sombra suave multicapa estilo moderno
        g2.setColor(new Color(43, 36, 29, 18));
        g2.fill(new RoundRectangle2D.Double(offsetX - 8, offsetY - 4, actualSize + 16, actualSize + 18, 22, 22));
        g2.setColor(new Color(43, 36, 29, 28));
        g2.fill(new RoundRectangle2D.Double(offsetX - 6, offsetY - 3, actualSize + 12, actualSize + 14, 18, 18));

        // Marco fino moderno
        g2.setColor(replayBanner ? UiTheme.BOARD_FRAME_REPLAY : UiTheme.BOARD_FRAME);
        g2.fill(new RoundRectangle2D.Double(offsetX - 5, offsetY - 5, actualSize + 10, actualSize + 10, 16, 16));

        // Recorte redondeado para el tablero interior
        Shape prevClip = g2.getClip();
        g2.setClip(new RoundRectangle2D.Double(offsetX, offsetY, actualSize, actualSize, 12, 12));

        Font coordFont = UiTheme.font(Font.BOLD, Math.max(9, tile / 6));
        g2.setFont(coordFont);

        Square lastFrom = lastMove != null ? Square.of(lastMove.from()) : null;
        Square lastTo = lastMove != null ? Square.of(lastMove.to()) : null;

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                int fileIndex = flipped ? 7 - col : col;
                int rankIndex = flipped ? row : 7 - row;
                Square square = Square.of(fileIndex, rankIndex);

                boolean isLight = (fileIndex + rankIndex) % 2 != 0;
                Color tileColor = isLight ? UiTheme.BOARD_LIGHT : UiTheme.BOARD_DARK;

                if (square.equals(lastFrom) || square.equals(lastTo)) {
                    tileColor = isLight ? UiTheme.BOARD_LAST_LIGHT : UiTheme.BOARD_LAST_DARK;
                }
                if (square.equals(selectedSquare)) {
                    tileColor = UiTheme.BOARD_SELECTED;
                }

                int sx = offsetX + col * tile;
                int sy = offsetY + row * tile;

                g2.setColor(tileColor);
                g2.fillRect(sx, sy, tile, tile);

                // Coordenadas sutiles
                Color coordColor = isLight ? UiTheme.BOARD_DARK : UiTheme.BOARD_LIGHT;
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
                        g2.setColor(CAPTURE_RING);
                        g2.setStroke(new BasicStroke(Math.max(2.6f, tile * 0.08f)));
                        g2.draw(new Ellipse2D.Double(sx + tile * 0.09, sy + tile * 0.09, tile * 0.82, tile * 0.82));
                    } else {
                        g2.setColor(LEGAL_DOT);
                        double r = tile * 0.27;
                        g2.fill(new Ellipse2D.Double(sx + (tile - r) / 2.0, sy + (tile - r) / 2.0, r, r));
                    }
                }

                if (pieceOpt.isPresent()) {
                    drawVectorPiece(g2, pieceOpt.get(), sx, sy, tile);
                }
            }
        }

        g2.setClip(prevClip);
        g2.dispose();
    }

    private void drawVectorPiece(Graphics2D g2, Piece piece, int sx, int sy, int tile) {
        double cx = sx + tile / 2.0;
        double s = tile / 100.0;

        Color fill = piece.isWhite() ? new Color(255, 253, 248) : new Color(47, 37, 30);
        Color stroke = piece.isWhite() ? new Color(58, 44, 32) : new Color(239, 230, 216);
        Color detail = piece.isWhite() ? new Color(115, 96, 78) : new Color(198, 184, 166);

        g2.setColor(new Color(0, 0, 0, 42));
        g2.fill(new Ellipse2D.Double(sx + 20 * s, sy + 82 * s, 60 * s, 10 * s));

        g2.setStroke(new BasicStroke((float) Math.max(1.3, 2.3 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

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
            fillAndStroke(g2, new Ellipse2D.Double(cx - 14 * s, sy + 20 * s, 28 * s, 28 * s), fill, stroke);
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
            g2.setColor(stroke);
            g2.setStroke(new BasicStroke((float) Math.max(2.0, 4.0 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine((int) cx, (int) (sy + 11 * s), (int) cx, (int) (sy + 28 * s));
            g2.drawLine((int) (cx - 8 * s), (int) (sy + 18 * s), (int) (cx + 8 * s), (int) (sy + 18 * s));

            g2.setStroke(new BasicStroke((float) Math.max(1.3, 2.3 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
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

    private void fillAndStroke(Graphics2D g2, Shape shape, Color fill, Color stroke) {
        g2.setColor(fill);
        g2.fill(shape);
        g2.setColor(stroke);
        g2.draw(shape);
    }
}
