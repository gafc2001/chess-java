package dominio.puertos;

import dominio.enums.Color;
import dominio.enums.TipoPieza;

import java.util.Map;

/**
 * Contrato para guardar los diseños 3D personalizados de cada usuario.
 * Cada usuario tiene como máximo UN diseño por bando y tipo de ficha.
 */
public interface RepositorioFichasPersonalizadas {

    /** Guarda (o reemplaza) el diseño del usuario para ese bando y tipo de ficha. Contenido en formato OBJ. */
    void guardar(String nombreUsuario, Color color, TipoPieza tipo, String contenidoObj);

    /** Elimina el diseño del usuario para ese bando y tipo de ficha. Devuelve {@code true} si existía. */
    boolean eliminar(String nombreUsuario, Color color, TipoPieza tipo);

    /** Diseños del usuario: bando → (tipo de ficha → contenido OBJ). Solo incluye los que existen. */
    Map<Color, Map<TipoPieza, String>> obtenerDisenos(String nombreUsuario);

    /** Ruta legible de dónde se guardan los diseños (para mostrarla al usuario). */
    String ubicacion();
}
