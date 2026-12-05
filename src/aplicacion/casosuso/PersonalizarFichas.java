package aplicacion.casosuso;

import dominio.enums.Color;
import dominio.enums.TipoPieza;
import dominio.modelos.Usuario;
import dominio.puertos.RepositorioFichasPersonalizadas;

import java.util.Map;

/**
 * Caso de uso: cada usuario personaliza sus fichas con diseños 3D propios.
 *
 * <ul>
 *   <li>Un solo diseño por bando y tipo de ficha: asignar uno nuevo reemplaza el anterior.
 *       Así cada bando puede usar un set distinto.</li>
 *   <li>Se puede quitar para volver al diseño predeterminado.</li>
 *   <li>Los diseños son privados: solo se leen los del usuario indicado.</li>
 * </ul>
 */
public class PersonalizarFichas {

    private final RepositorioFichasPersonalizadas repositorio;

    public PersonalizarFichas(RepositorioFichasPersonalizadas repositorio) {
        this.repositorio = repositorio;
    }

    public void asignarDiseno(Usuario usuario, Color color, TipoPieza tipo, String contenidoObj) {
        validar(usuario, color, tipo);
        if (contenidoObj == null || contenidoObj.isBlank())
            throw new IllegalArgumentException("El diseño está vacío");
        repositorio.guardar(usuario.getNombreUsuario(), color, tipo, contenidoObj);
    }

    public boolean quitarDiseno(Usuario usuario, Color color, TipoPieza tipo) {
        validar(usuario, color, tipo);
        return repositorio.eliminar(usuario.getNombreUsuario(), color, tipo);
    }

    /** Diseños del usuario: bando → (tipo de ficha → contenido OBJ). */
    public Map<Color, Map<TipoPieza, String>> obtenerDisenos(Usuario usuario) {
        if (usuario == null) return Map.of();
        return repositorio.obtenerDisenos(usuario.getNombreUsuario());
    }

    public String ubicacion() { return repositorio.ubicacion(); }

    private static void validar(Usuario usuario, Color color, TipoPieza tipo) {
        if (usuario == null) throw new IllegalStateException("No hay una sesión iniciada");
        if (color == null) throw new IllegalArgumentException("Falta el bando de la ficha");
        if (tipo == null) throw new IllegalArgumentException("Falta el tipo de ficha");
    }
}
