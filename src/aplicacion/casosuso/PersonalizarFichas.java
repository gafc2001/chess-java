package aplicacion.casosuso;

import dominio.enums.TipoPieza;
import dominio.modelos.Usuario;
import dominio.puertos.RepositorioFichasPersonalizadas;

import java.util.Map;

/**
 * Caso de uso: cada usuario personaliza sus fichas con diseños 3D propios.
 *
 * <ul>
 *   <li>Un solo diseño por tipo de ficha: asignar uno nuevo reemplaza el anterior.</li>
 *   <li>Se puede quitar para volver al diseño predeterminado.</li>
 *   <li>Los diseños son privados: solo se leen los del usuario indicado.</li>
 * </ul>
 */
public class PersonalizarFichas {

    private final RepositorioFichasPersonalizadas repositorio;

    public PersonalizarFichas(RepositorioFichasPersonalizadas repositorio) {
        this.repositorio = repositorio;
    }

    public void asignarDiseno(Usuario usuario, TipoPieza tipo, String contenidoObj) {
        validar(usuario, tipo);
        if (contenidoObj == null || contenidoObj.isBlank())
            throw new IllegalArgumentException("El diseño está vacío");
        repositorio.guardar(usuario.getNombreUsuario(), tipo, contenidoObj);
    }

    public boolean quitarDiseno(Usuario usuario, TipoPieza tipo) {
        validar(usuario, tipo);
        return repositorio.eliminar(usuario.getNombreUsuario(), tipo);
    }

    public Map<TipoPieza, String> obtenerDisenos(Usuario usuario) {
        if (usuario == null) return Map.of();
        return repositorio.obtenerDisenos(usuario.getNombreUsuario());
    }

    public String ubicacion() { return repositorio.ubicacion(); }

    private static void validar(Usuario usuario, TipoPieza tipo) {
        if (usuario == null) throw new IllegalStateException("No hay una sesión iniciada");
        if (tipo == null) throw new IllegalArgumentException("Falta el tipo de ficha");
    }
}
