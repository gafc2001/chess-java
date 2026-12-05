package chess3d;

import chess3d.api.Board3DTheme;
import chess3d.api.PieceColor;
import chess3d.api.PieceType;
import chess3d.api.Square;
import chess3d.api.SquareClickListener;
import chess3d.geometry.Mesh;
import chess3d.geometry.ObjIO;
import chess3d.render.Board3DPanel;

import javax.swing.JComponent;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Collection;

/**
 * PUNTO DE ENTRADA del módulo 3D. Es lo único que tu proyecto necesita usar.
 *
 * <p>El módulo no conoce las reglas del ajedrez: solo dibuja lo que le digas y avisa
 * de los clics. Tu lógica decide qué es legal y luego actualiza la vista.
 *
 * <pre>{@code
 * Board3DService board = new Board3DService();
 * frame.add(board.getComponent());
 * board.loadFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR");
 * board.onSquareClicked(sq -> miControlador.casillaPulsada(sq.file(), sq.rank()));
 * }</pre>
 *
 * Para llevarlo a otro proyecto basta con copiar la carpeta {@code chess3d}.
 */
public final class Board3DService {

    private final Board3DPanel panel;

    public Board3DService() { this(Board3DTheme.classicWood()); }

    public Board3DService(Board3DTheme theme) { this.panel = new Board3DPanel(theme); }

    /** Componente Swing para añadir a un JFrame / JPanel. */
    public JComponent getComponent() { return panel; }

    // ---- Piezas

    public void setPiece(Square square, PieceType type, PieceColor color) { panel.setPiece(square, type, color); }
    public void setPiece(String square, PieceType type, PieceColor color) { setPiece(Square.of(square), type, color); }
    public void removePiece(Square square) { panel.removePiece(square); }
    public void clear() { panel.clearPieces(); }

    /** Mueve visualmente una pieza (no valida nada: eso lo hace tu lógica). */
    public void movePiece(Square from, Square to) {
        PieceType t = panel.pieceTypeAt(from);
        PieceColor c = panel.pieceColorAt(from);
        if (t == null) return;
        panel.removePiece(from);
        panel.setPiece(to, t, c);
    }

    public PieceType pieceTypeAt(Square square)   { return panel.pieceTypeAt(square); }
    public PieceColor pieceColorAt(Square square) { return panel.pieceColorAt(square); }

    /**
     * Carga la colocación de piezas desde FEN (solo el primer campo, el resto se ignora).
     * Es la forma más fácil de conectar CUALQUIER lógica: genera un FEN y llama aquí.
     */
    public void loadFen(String fen) {
        panel.clearPieces();
        String placement = fen.trim().split("\\s+")[0];
        String[] rows = placement.split("/");
        if (rows.length != 8) throw new IllegalArgumentException("FEN no válido: " + fen);
        for (int r = 0; r < 8; r++) {
            int rank = 7 - r, file = 0;
            for (char ch : rows[r].toCharArray()) {
                if (Character.isDigit(ch)) { file += ch - '0'; continue; }
                PieceColor color = Character.isUpperCase(ch) ? PieceColor.WHITE : PieceColor.BLACK;
                panel.setPiece(new Square(file, rank), PieceType.fromFenChar(ch), color);
                file++;
            }
        }
    }

    // ---- Fichas personalizadas (modelos 3D propios)

    /**
     * Lee un modelo .obj y lo prepara para usarlo como ficha (simplificado, de pie, centrado).
     * Es lento con modelos grandes: llámalo fuera del hilo de Swing.
     */
    public static Mesh importModel(Path objFile) throws IOException { return ObjIO.read(objFile); }

    /** Lee un modelo desde texto OBJ (por ejemplo, uno guardado con {@link #exportModel}). */
    public static Mesh importModel(String objText) throws IOException { return ObjIO.read(objText); }

    /** Convierte un modelo ya preparado a texto OBJ, listo para guardarlo en disco. */
    public static String exportModel(Mesh model) { return ObjIO.write(model); }

    /** Usa un modelo propio para ese tipo de ficha (ambos bandos, con su color). Uno por tipo. */
    public void setCustomPieceModel(PieceType type, Mesh model) { panel.setCustomShape(type, model); }

    /** Usa un modelo propio para ese tipo de ficha solo en un bando. Uno por bando y tipo. */
    public void setCustomPieceModel(PieceType type, PieceColor color, Mesh model) {
        panel.setCustomShape(type, color, model);
    }

    /** Vuelve al diseño predeterminado para ese tipo de ficha (ambos bandos). */
    public void removeCustomPieceModel(PieceType type) { panel.clearCustomShape(type); }

    /** Vuelve al diseño predeterminado para ese tipo de ficha en un bando. */
    public void removeCustomPieceModel(PieceType type, PieceColor color) { panel.clearCustomShape(type, color); }

    /** {@code true} si ese tipo de ficha usa un modelo propio en algún bando. */
    public boolean hasCustomPieceModel(PieceType type) {
        return hasCustomPieceModel(type, PieceColor.WHITE) || hasCustomPieceModel(type, PieceColor.BLACK);
    }

    public boolean hasCustomPieceModel(PieceType type, PieceColor color) { return panel.hasCustomShape(type, color); }

    // ---- Interacción y aspecto

    public void onSquareClicked(SquareClickListener listener) { panel.addSquareClickListener(listener); }
    public void setSelected(Square square) { panel.setSelected(square); }
    public Square getSelected() { return panel.getSelected(); }
    public void setHighlights(Collection<Square> squares) { panel.setHighlights(squares); }
    public void clearHighlights() { panel.setHighlights(null); }
    public void setTheme(Board3DTheme theme) { panel.setTheme(theme); }
    public void setViewFrom(PieceColor side) { panel.setViewFrom(side); }
    public void resetCamera() { panel.resetCamera(); }
}
