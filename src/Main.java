import presentacion.controladores.ControladorLogin;
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(ControladorLogin::abrirLogin);
    }
}
