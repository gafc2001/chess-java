import aplicacion.Sesion;
import presentacion.vistas.VistaJuego;
import presentacion.vistas.VistaPersonalizarFichas;

import javax.swing.SwingUtilities;

/**
 * Abre el tablero directamente, SIN iniciar sesión ni conectarse a la base de datos
 * (modo invitado). Útil para probar el tablero 3D y las fichas personalizadas.
 *
 * <pre>
 *   java -cp Chess.jar LanzadorTablero              → partida 1vs1 local
 *   java -cp Chess.jar LanzadorTablero personalizar → pantalla de fichas personalizadas
 * </pre>
 *
 * En este modo no se guardan estadísticas ni hay partidas online. Los diseños de fichas
 * se guardan como los del usuario "invitado".
 */
public class LanzadorTablero {
    public static void main(String[] args) {
        boolean personalizar = args.length > 0 && args[0].equalsIgnoreCase("personalizar");
        SwingUtilities.invokeLater(() -> {
            Sesion.iniciarComoInvitado();
            if (personalizar) {
                new VistaPersonalizarFichas().mostrar();
            } else {
                VistaJuego.abrirLocal(null);   // con pantalla de carga mientras se preparan las fichas 3D
            }
        });
    }
}
