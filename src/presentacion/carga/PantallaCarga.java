package presentacion.carga;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Window;

/**
 * Ventana de carga ligera: un mensaje y una barra de progreso indeterminada.
 *
 * <p>Es modal: mientras se ve, la ventana de atrás no recibe clics (evita abrir dos veces lo mismo).
 * No se usa directamente: la muestra y la cierra {@link Cargador}.
 */
final class PantallaCarga extends JDialog {

    PantallaCarga(Window padre, String mensaje) {
        super(padre, ModalityType.APPLICATION_MODAL);
        setUndecorated(true);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);

        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.BLACK, 2),
                BorderFactory.createEmptyBorder(20, 28, 22, 28)));

        JLabel lblMensaje = new JLabel(mensaje, SwingConstants.CENTER);
        lblMensaje.setFont(new Font("Roboto", Font.BOLD, 16));
        panel.add(lblMensaje, BorderLayout.CENTER);

        JProgressBar barra = new JProgressBar();
        barra.setIndeterminate(true);
        barra.setPreferredSize(new Dimension(280, 10));
        barra.setForeground(Color.BLACK);
        barra.setBorderPainted(false);
        panel.add(barra, BorderLayout.SOUTH);

        setContentPane(panel);
        pack();
        setLocationRelativeTo(padre);
    }
}
