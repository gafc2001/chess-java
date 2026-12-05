package aplicacion;

import dominio.modelos.Usuario;

public class Sesion {
    private static Sesion instancia;
    private Usuario usuario;
    private boolean invitado;

    private Sesion() {}

    private static synchronized Sesion getInstancia() {
        if (instancia == null) {
            instancia = new Sesion();
        }
        return instancia;
    }

    public static void iniciarSesion(Usuario usuario) {
        getInstancia().usuario = usuario;
        getInstancia().invitado = false;
    }

    /**
     * Modo invitado: permite jugar sin iniciar sesión. No usa la base de datos
     * (no guarda estadísticas ni abre el menú online).
     */
    public static void iniciarComoInvitado() {
        getInstancia().usuario = new Usuario("invitado", "Invitado", "", "");
        getInstancia().invitado = true;
    }

    public static boolean esInvitado() {
        return getInstancia().invitado;
    }

    public static Usuario usuario() {
        return getInstancia().usuario;
    }

    public static void cerrarSesion() {
        getInstancia().usuario = null;
        getInstancia().invitado = false;
    }
}
