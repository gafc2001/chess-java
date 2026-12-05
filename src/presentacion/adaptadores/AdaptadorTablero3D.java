package presentacion.adaptadores;

import chess3d.Board3DService;
import chess3d.api.PieceColor;
import chess3d.api.PieceType;
import chess3d.api.Square;
import chess3d.geometry.Mesh;
import dominio.enums.Color;
import dominio.enums.TipoPieza;
import dominio.modelos.Posicion;
import dominio.modelos.Tablero;
import dominio.modelos.piezas.Pieza;
import presentacion.carga.CacheModelos;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Puente entre el dominio del juego y el módulo {@code chess3d}.
 * Es la única clase que conoce a los dos: si llevas chess3d a otro proyecto,
 * solo tienes que reescribir este adaptador para el modelo de ese proyecto.
 *
 * <p>Conversión de coordenadas: en el dominio la fila 0 es la fila 8 (lado de las negras);
 * en chess3d el rank 0 es la fila 1. La columna coincide.
 */
public final class AdaptadorTablero3D {

    private AdaptadorTablero3D() { }

    public static Square aSquare(Posicion p) {
        return new Square(p.getColumna(), 7 - p.getFila());
    }

    public static Posicion aPosicion(Square s) {
        return new Posicion(7 - s.rank(), s.file());
    }

    public static PieceColor aPieceColor(Color c) {
        return c == Color.BLANCO ? PieceColor.WHITE : PieceColor.BLACK;
    }

    public static PieceType aPieceType(TipoPieza t) {
        return switch (t) {
            case REY -> PieceType.KING;
            case REINA -> PieceType.QUEEN;
            case TORRE -> PieceType.ROOK;
            case ALFIL -> PieceType.BISHOP;
            case CABALLO -> PieceType.KNIGHT;
            case PEON -> PieceType.PAWN;
        };
    }

    /**
     * Aplica a la vista 3D los diseños personalizados (bando → (tipo → contenido OBJ)).
     * Usa {@link CacheModelos}: un diseño ya procesado antes no se vuelve a procesar.
     * Un diseño dañado se ignora y esa ficha conserva el diseño predeterminado.
     */
    public static void aplicarDisenos(Board3DService vista, Map<Color, Map<TipoPieza, String>> disenos) {
        for (Map.Entry<Color, Map<TipoPieza, String>> bando : disenos.entrySet()) {
            for (Map.Entry<TipoPieza, String> e : bando.getValue().entrySet()) {
                try {
                    vista.setCustomPieceModel(aPieceType(e.getKey()), aPieceColor(bando.getKey()),
                            CacheModelos.modelo(e.getValue()));
                } catch (IOException | RuntimeException ex) {
                    System.err.println("Diseño de " + e.getKey() + " (" + bando.getKey() + ") ignorado: " + ex.getMessage());
                }
            }
        }
    }

    /** Aplica diseños ya procesados (bando → (tipo → modelo)), p. ej. los de {@link CacheModelos#disenosDe}. */
    public static void aplicarModelos(Board3DService vista, Map<Color, Map<TipoPieza, Mesh>> modelos) {
        for (Map.Entry<Color, Map<TipoPieza, Mesh>> bando : modelos.entrySet()) {
            for (Map.Entry<TipoPieza, Mesh> e : bando.getValue().entrySet()) {
                vista.setCustomPieceModel(aPieceType(e.getKey()), aPieceColor(bando.getKey()), e.getValue());
            }
        }
    }

    /**
     * Vuelca el estado del tablero del dominio en la vista 3D.
     *
     * @param seleccion   casilla seleccionada o {@code null}
     * @param movimientos casillas a resaltar (jugadas posibles) o {@code null}
     */
    public static void sincronizar(Board3DService vista, Tablero tablero,
                                   Posicion seleccion, List<Posicion> movimientos) {
        vista.clear();
        for (int fila = 0; fila < 8; fila++) {
            for (int col = 0; col < 8; col++) {
                Pieza pieza = tablero.getPieza(new Posicion(fila, col));
                if (pieza != null) {
                    vista.setPiece(aSquare(new Posicion(fila, col)),
                                   aPieceType(pieza.getTipo()),
                                   aPieceColor(pieza.getColor()));
                }
            }
        }
        vista.setSelected(seleccion == null ? null : aSquare(seleccion));
        List<Square> resaltadas = new ArrayList<>();
        if (movimientos != null) for (Posicion p : movimientos) if (p.esValida()) resaltadas.add(aSquare(p));
        vista.setHighlights(resaltadas);
    }
}
