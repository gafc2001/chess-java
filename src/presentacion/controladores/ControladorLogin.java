package presentacion.controladores;

import aplicacion.casosuso.IniciarSesion;
import dominio.modelos.Usuario;
import infraestructura.persistencia.RepositorioUsuarioMySQL;
import presentacion.carga.CacheModelos;
import presentacion.carga.Cargador;
import presentacion.vistas.VistaLogin;
import presentacion.vistas.VistaMenuPrincipal;
import javax.swing.JOptionPane;

public class ControladorLogin {
    private VistaLogin vista;
    private IniciarSesion iniciarSesion;

    /**
     * Crea la pantalla de login ya conectada a su controlador y la muestra.
     * Úsalo siempre para abrir el login: un {@code new VistaLogin()} suelto no tiene controlador
     * y falla al pulsar "Ingresar".
     */
    public static void abrirLogin() {
        IniciarSesion iniciarSesion = new IniciarSesion(new RepositorioUsuarioMySQL());
        new ControladorLogin(new VistaLogin(), iniciarSesion).iniciar();
    }

    public ControladorLogin(VistaLogin vista, IniciarSesion iniciarSesion) {
        this.vista = vista;
        this.iniciarSesion = iniciarSesion;
        this.vista.setControlador(this);
    }

    public void iniciar() {
        vista.mostrar();
    }

    public void login(String correo, String clave) {
        // La consulta (y la primera conexión al servidor) va en segundo plano con pantalla de carga
        Cargador.ejecutar(vista, "Iniciando sesión...", () -> iniciarSesion.ejecutar(correo, clave), usuario -> {
            if (usuario != null) {
                // Las fichas 3D del usuario se preparan mientras lee el mensaje de bienvenida
                CacheModelos.precargar(usuario);
                JOptionPane.showMessageDialog(vista, "Bienvenido " + usuario.getNombreUsuario() + "!");

                VistaMenuPrincipal menuPrincipal = new VistaMenuPrincipal();
                menuPrincipal.mostrar();

                vista.cerrar();
            } else {
                JOptionPane.showMessageDialog(vista, "Credenciales incorrectas", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }, error -> JOptionPane.showMessageDialog(vista,
                "No se pudo conectar con el servidor:\n" + causa(error).getMessage(),
                "Error de conexión", JOptionPane.ERROR_MESSAGE));
    }

    private static Throwable causa(Throwable t) {
        while (t.getCause() != null) t = t.getCause();
        return t;
    }
}
