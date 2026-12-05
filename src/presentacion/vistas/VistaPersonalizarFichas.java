package presentacion.vistas;

import aplicacion.Sesion;
import aplicacion.casosuso.PersonalizarFichas;
import chess3d.Board3DService;
import chess3d.api.Square;
import chess3d.geometry.Mesh;
import dominio.enums.TipoPieza;
import dominio.modelos.Usuario;
import infraestructura.almacenamiento.RepositorioFichasLocal;
import presentacion.adaptadores.AdaptadorTablero3D;

import javax.swing.*;
import javax.swing.border.LineBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.EnumMap;
import java.util.Map;

/**
 * Pantalla donde cada usuario asigna un diseño 3D propio (.obj) a cada tipo de ficha.
 * Los diseños se guardan en la carpeta local {@code fichas3d/} y solo los ve ese usuario.
 */
public class VistaPersonalizarFichas extends JFrame {

    /** Posición de muestra: una ficha de cada tipo por bando. */
    private static final String FEN_MUESTRA = "8/8/2pnbrqk/8/8/2PNBRQK/8/8";
    private static final TipoPieza[] ORDEN = {
            TipoPieza.PEON, TipoPieza.CABALLO, TipoPieza.ALFIL, TipoPieza.TORRE, TipoPieza.REINA, TipoPieza.REY};

    private final PersonalizarFichas personalizarFichas;
    private final Usuario usuario;
    private final Board3DService vistaPrevia = new Board3DService();
    private final Map<TipoPieza, JLabel> etiquetasEstado = new EnumMap<>(TipoPieza.class);
    private final Map<TipoPieza, JButton> botonesQuitar = new EnumMap<>(TipoPieza.class);
    private final Map<TipoPieza, JButton> botonesCargar = new EnumMap<>(TipoPieza.class);
    private File ultimaCarpeta;

    public VistaPersonalizarFichas() {
        this(new PersonalizarFichas(new RepositorioFichasLocal()));
    }

    public VistaPersonalizarFichas(PersonalizarFichas personalizarFichas) {
        this.personalizarFichas = personalizarFichas;
        this.usuario = Sesion.usuario();
        initComponents();
        vistaPrevia.loadFen(FEN_MUESTRA);
        Map<TipoPieza, String> disenos = personalizarFichas.obtenerDisenos(usuario);
        AdaptadorTablero3D.aplicarDisenos(vistaPrevia, disenos);
        for (TipoPieza t : TipoPieza.values()) actualizarFila(t, disenos.containsKey(t));
    }

    private void initComponents() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setUndecorated(true);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        JPanel principal = new JPanel(new BorderLayout());
        principal.setBackground(Color.WHITE);

        // Barra superior con la X para volver al menú
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        barra.setBackground(Color.WHITE);
        JLabel lblCerrar = new JLabel("X");
        lblCerrar.setFont(new Font("Roboto Light", Font.BOLD, 24));
        lblCerrar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblCerrar.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { volverAlMenu(); }
            @Override public void mouseEntered(MouseEvent e) { lblCerrar.setForeground(Color.RED); }
            @Override public void mouseExited(MouseEvent e) { lblCerrar.setForeground(Color.BLACK); }
        });
        barra.add(lblCerrar);
        principal.add(barra, BorderLayout.NORTH);

        // Centro: vista previa 3D a la izquierda, opciones a la derecha
        JPanel centro = new JPanel(new GridBagLayout());
        centro.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1;

        gbc.gridx = 0;
        gbc.weightx = 1;
        vistaPrevia.getComponent().setPreferredSize(new Dimension(500, 500));
        gbc.insets = new Insets(10, 40, 30, 20);
        centro.add(vistaPrevia.getComponent(), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0;
        gbc.insets = new Insets(10, 20, 30, 40);
        centro.add(crearPanelOpciones(), gbc);

        principal.add(centro, BorderLayout.CENTER);
        setContentPane(principal);
    }

    private JPanel crearPanelOpciones() {
        JPanel panel = new JPanel(new BorderLayout(0, 20));
        panel.setBackground(Color.WHITE);
        panel.setPreferredSize(new Dimension(560, 600));
        panel.setMinimumSize(new Dimension(560, 400));

        JPanel cabecera = new JPanel();
        cabecera.setLayout(new BoxLayout(cabecera, BoxLayout.Y_AXIS));
        cabecera.setBackground(Color.WHITE);
        JLabel titulo = new JLabel("PERSONALIZAR FICHAS 3D");
        titulo.setFont(new Font("Roboto Medium", Font.BOLD, 30));
        JLabel subtitulo = new JLabel("<html><div style='width:430px'>Carga un modelo 3D (.obj) para cada tipo de ficha. Se ajusta solo "
                + "a la casilla. Si el modelo trae colores (de vértice o de su archivo .mtl) se conservan; "
                + "las partes sin color toman el color de cada bando. Solo puedes tener <b>un diseño por ficha</b>: "
                + "cargar otro reemplaza al anterior.</div></html>");
        subtitulo.setFont(new Font("Roboto", Font.PLAIN, 14));
        cabecera.add(titulo);
        cabecera.add(Box.createVerticalStrut(8));
        cabecera.add(subtitulo);
        panel.add(cabecera, BorderLayout.NORTH);

        JPanel filas = new JPanel(new GridBagLayout());
        filas.setBackground(Color.WHITE);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(8, 6, 8, 6);
        g.anchor = GridBagConstraints.WEST;
        g.gridy = 0;
        for (TipoPieza tipo : ORDEN) {
            g.gridx = 0; g.weightx = 0;
            JLabel nombre = new JLabel(nombre(tipo));
            nombre.setFont(new Font("Roboto", Font.BOLD, 18));
            nombre.setPreferredSize(new Dimension(90, 30));
            filas.add(nombre, g);

            g.gridx = 1; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL;
            JLabel estado = new JLabel();
            estado.setFont(new Font("Roboto", Font.PLAIN, 14));
            etiquetasEstado.put(tipo, estado);
            filas.add(estado, g);
            g.fill = GridBagConstraints.NONE;

            g.gridx = 2; g.weightx = 0;
            JButton cargar = crearBoton("Cargar diseño", true);
            cargar.addActionListener(e -> cargarDiseno(tipo));
            botonesCargar.put(tipo, cargar);
            filas.add(cargar, g);

            g.gridx = 3;
            JButton quitar = crearBoton("Quitar", false);
            quitar.addActionListener(e -> quitarDiseno(tipo));
            botonesQuitar.put(tipo, quitar);
            filas.add(quitar, g);
            g.gridy++;
        }
        JPanel envoltura = new JPanel(new BorderLayout());
        envoltura.setBackground(Color.WHITE);
        envoltura.add(filas, BorderLayout.NORTH);
        panel.add(envoltura, BorderLayout.CENTER);

        JPanel pie = new JPanel();
        pie.setLayout(new BoxLayout(pie, BoxLayout.Y_AXIS));
        pie.setBackground(Color.WHITE);
        JLabel ubicacion = new JLabel("<html><div style='width:430px'><b>Se guardan en:</b> "
                + personalizarFichas.ubicacion()
                + "<br>Solo tú ves estos diseños; tu rival online ve sus propias fichas.</div></html>");
        ubicacion.setFont(new Font("Roboto", Font.PLAIN, 13));
        pie.add(ubicacion);
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            pie.add(Box.createVerticalStrut(8));
            JButton abrir = crearBoton("Abrir carpeta", false);
            abrir.addActionListener(e -> abrirCarpeta());
            pie.add(abrir);
        }
        panel.add(pie, BorderLayout.SOUTH);
        return panel;
    }

    // ------------------------------------------------------------------ Acciones

    private void cargarDiseno(TipoPieza tipo) {
        JFileChooser selector = new JFileChooser(ultimaCarpeta);
        selector.setDialogTitle("Diseño 3D para " + nombre(tipo));
        selector.setFileFilter(new FileNameExtensionFilter("Modelos 3D (*.obj)", "obj"));
        selector.setAcceptAllFileFilterUsed(false);
        if (selector.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File archivo = selector.getSelectedFile();
        ultimaCarpeta = archivo.getParentFile();

        JButton boton = botonesCargar.get(tipo);
        boton.setEnabled(false);
        etiquetasEstado.get(tipo).setText("Procesando " + archivo.getName() + "...");
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        // Leer y simplificar un modelo grande puede tardar: se hace fuera del hilo de la interfaz
        new SwingWorker<Mesh, Void>() {
            @Override protected Mesh doInBackground() throws Exception {
                return Board3DService.importModel(archivo.toPath());
            }

            @Override protected void done() {
                setCursor(Cursor.getDefaultCursor());
                boton.setEnabled(true);
                try {
                    Mesh modelo = get();
                    personalizarFichas.asignarDiseno(usuario, tipo, Board3DService.exportModel(modelo));
                    vistaPrevia.setCustomPieceModel(AdaptadorTablero3D.aPieceType(tipo), modelo);
                    seleccionarEnVistaPrevia(tipo);
                    actualizarFila(tipo, true);
                } catch (Exception ex) {
                    Throwable causa = ex.getCause() != null ? ex.getCause() : ex;
                    actualizarFila(tipo, personalizarFichas.obtenerDisenos(usuario).containsKey(tipo));
                    JOptionPane.showMessageDialog(VistaPersonalizarFichas.this,
                            "No se pudo usar el archivo " + archivo.getName() + ":\n" + causa.getMessage(),
                            "Diseño no válido", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void quitarDiseno(TipoPieza tipo) {
        int r = JOptionPane.showConfirmDialog(this,
                "¿Quitar tu diseño de " + nombre(tipo) + " y volver al predeterminado?",
                "Quitar diseño", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (r != JOptionPane.YES_OPTION) return;
        try {
            personalizarFichas.quitarDiseno(usuario, tipo);
            vistaPrevia.removeCustomPieceModel(AdaptadorTablero3D.aPieceType(tipo));
            seleccionarEnVistaPrevia(tipo);
            actualizarFila(tipo, false);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void abrirCarpeta() {
        try {
            File carpeta = new File(personalizarFichas.ubicacion());
            if (!carpeta.exists() && !carpeta.mkdirs()) throw new java.io.IOException("No se pudo crear la carpeta");
            Desktop.getDesktop().open(carpeta);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo abrir la carpeta: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void volverAlMenu() {
        if (Sesion.esInvitado()) {
            // Sin sesión no hay menú (usa la base de datos): se pasa directo a la partida
            new VistaJuego().mostrar();
            dispose();
            return;
        }
        new VistaMenuPrincipal().mostrar();
        dispose();
    }

    // ------------------------------------------------------------------ Utilidades

    private void actualizarFila(TipoPieza tipo, boolean personalizado) {
        JLabel estado = etiquetasEstado.get(tipo);
        estado.setText(personalizado ? "Diseño personalizado" : "Diseño predeterminado");
        estado.setForeground(personalizado ? new Color(30, 130, 60) : Color.DARK_GRAY);
        botonesQuitar.get(tipo).setEnabled(personalizado);
    }

    private void seleccionarEnVistaPrevia(TipoPieza tipo) {
        int columna = 2 + java.util.Arrays.asList(ORDEN).indexOf(tipo);
        vistaPrevia.setSelected(new Square(columna, 2));
    }

    private static JButton crearBoton(String texto, boolean principal) {
        JButton b = new JButton(texto);
        b.setFont(new Font("Roboto", Font.BOLD, 13));
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBackground(principal ? Color.BLACK : Color.WHITE);
        b.setForeground(principal ? Color.WHITE : Color.BLACK);
        b.setBorder(BorderFactory.createCompoundBorder(new LineBorder(Color.BLACK, 2),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)));
        return b;
    }

    private static String nombre(TipoPieza tipo) {
        return switch (tipo) {
            case PEON -> "Peón";
            case CABALLO -> "Caballo";
            case ALFIL -> "Alfil";
            case TORRE -> "Torre";
            case REINA -> "Reina";
            case REY -> "Rey";
        };
    }

    public void mostrar() { setVisible(true); }
}
