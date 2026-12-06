package presentacion.vistas;

import aplicacion.Sesion;
import aplicacion.casosuso.PersonalizarFichas;
import chess3d.Board3DService;
import chess3d.api.Square;
import chess3d.geometry.Mesh;
import dominio.enums.TipoPieza;
import dominio.modelos.Usuario;
import infraestructura.almacenamiento.CatalogoSetsFichas;
import infraestructura.almacenamiento.RepositorioFichasLocal;
import presentacion.adaptadores.AdaptadorTablero3D;
import presentacion.carga.CacheModelos;
import shared.utils.Sonidos;

import javax.swing.*;
import javax.swing.border.LineBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Pantalla donde cada usuario asigna un diseño 3D propio (.obj) a cada tipo de ficha de cada bando.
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
    private final CatalogoSetsFichas catalogoSets = new CatalogoSetsFichas();
    private final List<String> sets = new ArrayList<>(catalogoSets.sets());

    // ---- Easter egg: código Konami (↑ ↑ ↓ ↓ ← → ← → B A) desbloquea el set galáctico
    private static final int[] CODIGO_KONAMI = {
            KeyEvent.VK_UP, KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_DOWN,
            KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT,
            KeyEvent.VK_B, KeyEvent.VK_A};
    /** Desbloqueado durante toda la ejecución del juego: al volver a esta pantalla sigue visible. */
    private static boolean galacticoDesbloqueado;
    /** Cuántas teclas seguidas del código se llevan acertadas. */
    private int progresoKonami;
    /** Escucha las teclas de toda la ventana, tenga el foco el componente que sea. */
    private final KeyEventDispatcher detectorKonami = this::detectarKonami;
    private JComboBox<String> comboSets;
    private JButton botonAplicarSet;
    /** Bando que se está personalizando: el set y las filas de abajo se aplican solo a él. */
    private dominio.enums.Color bando = dominio.enums.Color.BLANCO;
    private File ultimaCarpeta;

    public VistaPersonalizarFichas() {
        this(new PersonalizarFichas(new RepositorioFichasLocal()));
    }

    public VistaPersonalizarFichas(PersonalizarFichas personalizarFichas) {
        this.personalizarFichas = personalizarFichas;
        this.usuario = Sesion.usuario();
        initComponents();
        vistaPrevia.loadFen(FEN_MUESTRA);
        AdaptadorTablero3D.aplicarDisenos(vistaPrevia, personalizarFichas.obtenerDisenos(usuario));
        refrescarFilas();
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(detectorKonami);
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
        JLabel subtitulo = new JLabel("<html><div style='width:430px'>Elige el bando y luego un set completo o un "
                + "modelo 3D (.obj) para cada tipo de ficha: cada bando puede usar un set distinto. Se ajusta solo a la casilla. Si el modelo trae colores (de vértice o de su archivo .mtl) se conservan; "
                + "las partes sin color toman el color de cada bando. Solo puedes tener <b>un diseño por ficha y bando</b>: "
                + "cargar otro reemplaza al anterior.</div></html>");
        subtitulo.setFont(new Font("Roboto", Font.PLAIN, 14));
        cabecera.add(titulo);
        cabecera.add(Box.createVerticalStrut(8));
        cabecera.add(subtitulo);
        cabecera.add(Box.createVerticalStrut(16));
        cabecera.add(crearSelectorBando());
        cabecera.add(Box.createVerticalStrut(12));
        cabecera.add(crearSelectorSet());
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

    /** Selector del bando que se personaliza (blancas o negras). */
    private JPanel crearSelectorBando() {
        JPanel selector = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        selector.setBackground(Color.WHITE);
        selector.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel etiqueta = new JLabel("Bando:  ");
        etiqueta.setFont(new Font("Roboto", Font.BOLD, 16));
        selector.add(etiqueta);

        ButtonGroup grupo = new ButtonGroup();
        for (dominio.enums.Color color : dominio.enums.Color.values()) {
            JToggleButton boton = new JToggleButton(nombreBando(color), color == bando);
            boton.setFont(new Font("Roboto", Font.BOLD, 13));
            boton.setFocusPainted(false);
            boton.setCursor(new Cursor(Cursor.HAND_CURSOR));
            boton.setBorder(BorderFactory.createCompoundBorder(new LineBorder(Color.BLACK, 2),
                    BorderFactory.createEmptyBorder(6, 16, 6, 16)));
            boton.addActionListener(e -> {
                bando = color;
                refrescarFilas();
            });
            grupo.add(boton);
            selector.add(boton);
            selector.add(Box.createHorizontalStrut(6));
        }
        return selector;
    }

    /** Selector para cambiar las seis fichas de un bando de una vez: el diseño predeterminado o un set listo para usar. */
    private JPanel crearSelectorSet() {
        JPanel selector = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        selector.setBackground(Color.WHITE);
        selector.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel etiqueta = new JLabel("Set completo:  ");
        etiqueta.setFont(new Font("Roboto", Font.BOLD, 16));
        selector.add(etiqueta);

        comboSets = new JComboBox<>();
        comboSets.addItem("Predeterminado");
        if (galacticoDesbloqueado && catalogoSets.existe(CatalogoSetsFichas.SET_GALACTICO))
            sets.add(CatalogoSetsFichas.SET_GALACTICO);
        for (String set : sets) comboSets.addItem(nombreSet(set));
        comboSets.setFont(new Font("Roboto", Font.PLAIN, 14));
        comboSets.setBackground(Color.WHITE);
        selector.add(comboSets);
        selector.add(Box.createHorizontalStrut(10));

        botonAplicarSet = crearBoton("Aplicar set", true);
        botonAplicarSet.addActionListener(e -> aplicarSet());
        selector.add(botonAplicarSet);
        return selector;
    }

    // ------------------------------------------------------------------ Acciones

    private void aplicarSet() {
        int indice = comboSets.getSelectedIndex();
        if (indice <= 0) {
            quitarTodos();
            return;
        }
        String set = sets.get(indice - 1);
        dominio.enums.Color color = bando;
        Map<TipoPieza, Path> archivos = catalogoSets.archivos(set);
        botonAplicarSet.setEnabled(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        // Se leen todos los modelos antes de guardar: si uno falla, no queda un set a medias
        new SwingWorker<Map<TipoPieza, Mesh>, Void>() {
            @Override protected Map<TipoPieza, Mesh> doInBackground() throws Exception {
                Map<TipoPieza, Mesh> modelos = new EnumMap<>(TipoPieza.class);
                for (Map.Entry<TipoPieza, Path> e : archivos.entrySet())
                    modelos.put(e.getKey(), Board3DService.importModel(e.getValue()));
                return modelos;
            }

            @Override protected void done() {
                setCursor(Cursor.getDefaultCursor());
                botonAplicarSet.setEnabled(true);
                try {
                    for (Map.Entry<TipoPieza, Mesh> e : get().entrySet()) {
                        String obj = Board3DService.exportModel(e.getValue());
                        personalizarFichas.asignarDiseno(usuario, color, e.getKey(), obj);
                        CacheModelos.recordar(obj, e.getValue());
                        vistaPrevia.setCustomPieceModel(AdaptadorTablero3D.aPieceType(e.getKey()),
                                AdaptadorTablero3D.aPieceColor(color), e.getValue());
                    }
                    refrescarFilas();
                } catch (Exception ex) {
                    Throwable causa = ex.getCause() != null ? ex.getCause() : ex;
                    refrescarFilas();
                    JOptionPane.showMessageDialog(VistaPersonalizarFichas.this,
                            "No se pudo aplicar el set " + nombreSet(set) + ":\n" + causa.getMessage(),
                            "Set no válido", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void quitarTodos() {
        int r = JOptionPane.showConfirmDialog(this,
                "¿Quitar tus diseños y volver al predeterminado en todas las fichas " + deBando(bando) + "?",
                "Set predeterminado", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (r != JOptionPane.YES_OPTION) return;
        try {
            for (TipoPieza tipo : TipoPieza.values()) {
                personalizarFichas.quitarDiseno(usuario, bando, tipo);
                vistaPrevia.removeCustomPieceModel(AdaptadorTablero3D.aPieceType(tipo), AdaptadorTablero3D.aPieceColor(bando));
            }
            refrescarFilas();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cargarDiseno(TipoPieza tipo) {
        JFileChooser selector = new JFileChooser(ultimaCarpeta);
        selector.setDialogTitle("Diseño 3D para " + nombre(tipo) + " " + deBando(bando));
        selector.setFileFilter(new FileNameExtensionFilter("Modelos 3D (*.obj)", "obj"));
        selector.setAcceptAllFileFilterUsed(false);
        if (selector.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File archivo = selector.getSelectedFile();
        ultimaCarpeta = archivo.getParentFile();
        dominio.enums.Color color = bando;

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
                    String obj = Board3DService.exportModel(modelo);
                    personalizarFichas.asignarDiseno(usuario, color, tipo, obj);
                    CacheModelos.recordar(obj, modelo);
                    vistaPrevia.setCustomPieceModel(AdaptadorTablero3D.aPieceType(tipo),
                            AdaptadorTablero3D.aPieceColor(color), modelo);
                    seleccionarEnVistaPrevia(tipo, color);
                    refrescarFilas();
                } catch (Exception ex) {
                    Throwable causa = ex.getCause() != null ? ex.getCause() : ex;
                    refrescarFilas();
                    JOptionPane.showMessageDialog(VistaPersonalizarFichas.this,
                            "No se pudo usar el archivo " + archivo.getName() + ":\n" + causa.getMessage(),
                            "Diseño no válido", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void quitarDiseno(TipoPieza tipo) {
        int r = JOptionPane.showConfirmDialog(this,
                "¿Quitar tu diseño de " + nombre(tipo) + " " + deBando(bando) + " y volver al predeterminado?",
                "Quitar diseño", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (r != JOptionPane.YES_OPTION) return;
        try {
            personalizarFichas.quitarDiseno(usuario, bando, tipo);
            vistaPrevia.removeCustomPieceModel(AdaptadorTablero3D.aPieceType(tipo), AdaptadorTablero3D.aPieceColor(bando));
            seleccionarEnVistaPrevia(tipo, bando);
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
            VistaJuego.abrirLocal(this);
            return;
        }
        new VistaMenuPrincipal().mostrar();
        dispose();
    }

    // ------------------------------------------------------------------ Utilidades

    /** Muestra en cada fila si el bando elegido tiene diseño propio para esa ficha. */
    private void refrescarFilas() {
        Map<TipoPieza, String> disenos = personalizarFichas.obtenerDisenos(usuario).getOrDefault(bando, Map.of());
        for (TipoPieza t : TipoPieza.values()) actualizarFila(t, disenos.containsKey(t));
    }

    private void actualizarFila(TipoPieza tipo, boolean personalizado) {
        JLabel estado = etiquetasEstado.get(tipo);
        estado.setText(personalizado ? "Diseño personalizado" : "Diseño predeterminado");
        estado.setForeground(personalizado ? new Color(30, 130, 60) : Color.DARK_GRAY);
        botonesQuitar.get(tipo).setEnabled(personalizado);
    }

    /** Resalta la ficha de muestra: las blancas están en la fila 3 y las negras en la 6. */
    private void seleccionarEnVistaPrevia(TipoPieza tipo, dominio.enums.Color color) {
        int columna = 2 + java.util.Arrays.asList(ORDEN).indexOf(tipo);
        vistaPrevia.setSelected(new Square(columna, color == dominio.enums.Color.BLANCO ? 2 : 5));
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

    private static String nombreBando(dominio.enums.Color color) {
        return color == dominio.enums.Color.BLANCO ? "Blancas" : "Negras";
    }

    /** "de las blancas" / "de las negras", para los mensajes. */
    private static String deBando(dominio.enums.Color color) {
        return "de las " + nombreBando(color).toLowerCase();
    }

    /** Nombre visible de un set a partir de su carpeta: {@code inca} → "Inca". */
    private static String nombreSet(String carpeta) {
        if (carpeta.equals(CatalogoSetsFichas.SET_GALACTICO)) return "Galáctico (secreto)";   // sin símbolos: no todas las fuentes los tienen
        return carpeta.isEmpty() ? carpeta : Character.toUpperCase(carpeta.charAt(0)) + carpeta.substring(1);
    }

    // ------------------------------------------------------------------ Código Konami

    /**
     * Sigue la secuencia ↑ ↑ ↓ ↓ ← → ← → B A mientras esta ventana está activa. Una tecla equivocada
     * reinicia la cuenta (si es ↑, cuenta como el inicio de un nuevo intento). Nunca consume la tecla.
     */
    private boolean detectarKonami(KeyEvent e) {
        if (e.getID() != KeyEvent.KEY_PRESSED || !isActive()) return false;
        int tecla = e.getKeyCode();
        if (tecla == CODIGO_KONAMI[progresoKonami]) {
            progresoKonami++;
        } else {
            // Un ↑ fuera de lugar empieza un intento nuevo; tras ↑ ↑, otro ↑ deja la cuenta en ↑ ↑
            progresoKonami = tecla != KeyEvent.VK_UP ? 0 : (progresoKonami == 2 ? 2 : 1);
        }
        if (progresoKonami == CODIGO_KONAMI.length) {
            progresoKonami = 0;
            SwingUtilities.invokeLater(this::desbloquearGalactico);
        }
        return false;
    }

    /** Suena el efecto y el set galáctico aparece (seleccionado) en el selector de sets. */
    private void desbloquearGalactico() {
        if (!catalogoSets.existe(CatalogoSetsFichas.SET_GALACTICO)) {
            System.err.println("Código Konami correcto, pero no se encontró el set galáctico");
            return;
        }
        Sonidos.reproducirDesbloqueo();
        galacticoDesbloqueado = true;
        int indice = sets.indexOf(CatalogoSetsFichas.SET_GALACTICO);
        if (indice < 0) {
            sets.add(CatalogoSetsFichas.SET_GALACTICO);
            comboSets.addItem(nombreSet(CatalogoSetsFichas.SET_GALACTICO));
            indice = sets.size() - 1;
        }
        comboSets.setSelectedIndex(indice + 1);   // +1: la primera opción es "Predeterminado"
        comboSets.requestFocusInWindow();
    }

    @Override
    public void dispose() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(detectorKonami);
        super.dispose();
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
