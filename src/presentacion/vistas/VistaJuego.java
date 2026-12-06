package presentacion.vistas;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.border.LineBorder;
import shared.utils.ImageUtil;
import dominio.modelos.piezas.Pieza;
import dominio.modelos.ColaMovimientos;
import dominio.modelos.NodoMovimiento;
import dominio.modelos.NodoMovimientoPendiente;
import dominio.modelos.Posicion;
import dominio.modelos.Tablero;
import dominio.modelos.Usuario;
import dominio.puertos.IGestionarJuego;
import aplicacion.Sesion;
import aplicacion.casosuso.GestionarJuego;
import dominio.puertos.RepositorioUsuario;
import infraestructura.persistencia.RepositorioUsuarioMySQL;
import infraestructura.persistencia.ServicioPartidaOnline;
import chess3d.Board3DService;
import chess3d.api.PieceColor;
import chess3d.geometry.Mesh;
import dominio.enums.TipoPieza;
import presentacion.adaptadores.AdaptadorTablero3D;
import presentacion.carga.CacheModelos;
import presentacion.carga.Cargador;
import java.util.Map;
import java.util.function.Function;

public class VistaJuego extends JFrame {

    private JPanel pnlTablero;
    private JPanel pnlInfo;
    private JPanel[][] casillas;

    // Vista 3D (módulo chess3d) y contenedor para alternar entre 2D y 3D
    private static final String CARTA_2D = "2D";
    private static final String CARTA_3D = "3D";
    private Board3DService tablero3D;
    private JPanel pnlContenedorTablero;
    private boolean vista3D = true;
    private JPanel pnlJugador1;
    private JPanel pnlJugador2;
    
    private IGestionarJuego gestionarJuego;
    private Posicion seleccionOrigen;
    private javax.swing.table.DefaultTableModel modeloTablaMovimientos;
    private JTable tablaMovimientos;
    private JButton btnRetrocederBlancas;
    private JButton btnRetrocederNegras;

    private boolean esOnline;
    private String idPartidaOnline;
    private boolean esCreador;
    private Timer timerSincronizacion;
    private Timer timerAplicarPendientes;
    private final ColaMovimientos movimientosPendientes = new ColaMovimientos();

    private final Color colorClaro = new Color(240, 217, 181);
    private final Color colorOscuro = new Color(181, 136, 99);

    /** Diseños 3D del usuario ya procesados; solo se usan al construir la ventana. */
    private Map<dominio.enums.Color, Map<TipoPieza, Mesh>> modelos3D;
    /** Sube con cada cambio local de la partida online: descarta lecturas de la BD que quedaron viejas. */
    private int versionLocal;
    /** Hay una consulta de sincronización en curso: no se encola otra. */
    private boolean sincronizando;

    // ------------------------------------------------------------------ Apertura con pantalla de carga

    /**
     * Abre una partida local. Los diseños 3D se preparan en segundo plano con pantalla de carga
     * (casi instantáneo si ya se precargaron) y luego se cierra {@code anterior}.
     */
    public static void abrirLocal(Window anterior) {
        abrir(anterior, modelos -> new VistaJuego(modelos));
    }

    /** Abre una partida online (ver {@link #abrirLocal}). */
    public static void abrirOnline(Window anterior, String idPartida, Usuario oponente, boolean esCreador) {
        abrir(anterior, modelos -> new VistaJuego(idPartida, oponente, esCreador, modelos));
    }

    private static void abrir(Window anterior,
                              Function<Map<dominio.enums.Color, Map<TipoPieza, Mesh>>, VistaJuego> crear) {
        Usuario usuario = Sesion.usuario();
        Cargador.ejecutar(anterior, "Preparando el tablero...", () -> CacheModelos.disenosDe(usuario), modelos -> {
            crear.apply(modelos).mostrar();
            if (anterior != null) anterior.dispose();
        });
    }

    // ------------------------------------------------------------------ Constructores

    /** Partida local. Prefiere {@link #abrirLocal}, que no congela la interfaz. */
    public VistaJuego() {
        this(CacheModelos.disenosDe(Sesion.usuario()));
    }

    private VistaJuego(Map<dominio.enums.Color, Map<TipoPieza, Mesh>> modelos) {
        this.esOnline = false;
        this.modelos3D = modelos;
        Usuario u1 = Sesion.usuario();
        Usuario u2 = new Usuario("jugador2", "Jugador", "Dos", "pass2");
        gestionarJuego = new GestionarJuego();
        gestionarJuego.crearPartida(u1, u2);

        initComponents();
        inicializarTablero();
        actualizarTablero();
        actualizarTurno();
        actualizarNombresJugadores();
    }

    /** Partida online. Prefiere {@link #abrirOnline}, que no congela la interfaz. */
    public VistaJuego(String idPartida, Usuario oponente, boolean esCreador) {
        this(idPartida, oponente, esCreador, CacheModelos.disenosDe(Sesion.usuario()));
    }

    private VistaJuego(String idPartida, Usuario oponente, boolean esCreador,
                       Map<dominio.enums.Color, Map<TipoPieza, Mesh>> modelos) {
        this.esOnline = true;
        this.idPartidaOnline = idPartida;
        this.esCreador = esCreador;
        this.modelos3D = modelos;

        Usuario u1 = esCreador ? Sesion.usuario() : oponente;
        Usuario u2 = esCreador ? oponente : Sesion.usuario();

        gestionarJuego = new GestionarJuego();
        gestionarJuego.crearPartida(u1, u2);

        initComponents();
        inicializarTablero();
        actualizarTablero();
        actualizarTurno();
        actualizarNombresJugadores();
        
        iniciarSincronizacionOnline();
    }

    private void initComponents() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setUndecorated(true);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        JPanel mainPanel = new JPanel(new GridBagLayout());
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;

        pnlTablero = new JPanel(new GridLayout(8, 8));

        tablero3D = new Board3DService();
        tablero3D.onSquareClicked(sq -> manejarClick(AdaptadorTablero3D.aPosicion(sq)));
        // Diseños 3D personalizados (ya procesados y en memoria): solo los del usuario con sesión
        AdaptadorTablero3D.aplicarModelos(tablero3D, modelos3D);
        modelos3D = null;   // el tablero ya tiene sus copias
        if (esOnline && !esCreador) {
            tablero3D.setViewFrom(PieceColor.BLACK);
        }

        pnlContenedorTablero = new JPanel(new CardLayout());
        pnlContenedorTablero.add(tablero3D.getComponent(), CARTA_3D);
        pnlContenedorTablero.add(pnlTablero, CARTA_2D);

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0.66;
        int padding = 50;
        gbc.insets = new Insets(padding, padding, padding, padding);
        mainPanel.add(pnlContenedorTablero, gbc);
        gbc.insets = new Insets(0, 0, 0, 0);

        pnlInfo = new JPanel(new GridLayout(2, 1));
        pnlInfo.setBackground(Color.WHITE);
        
        pnlJugador2 = crearPanelJugador("Jugador 2 (Negras)", "assets/images/user.png");
        pnlInfo.add(pnlJugador2);
        
        pnlJugador1 = crearPanelJugador("Jugador 1 (Blancas)", "assets/images/user.png");
        pnlInfo.add(pnlJugador1);

        btnRetrocederNegras = crearBotonRetroceso(dominio.enums.Color.NEGRO);
        pnlJugador2.add(btnRetrocederNegras);
        btnRetrocederBlancas = crearBotonRetroceso(dominio.enums.Color.BLANCO);
        pnlJugador1.add(btnRetrocederBlancas);

        gbc.gridx = 1;
        gbc.weightx = 0.33;
        mainPanel.add(pnlInfo, gbc);

        JButton btnSalir = new JButton("Volver al Menú");
        btnSalir.addActionListener(e -> salirDeLaPartida());
        JPanel pnlBoton = new JPanel();
        pnlBoton.add(btnSalir);
        pnlInfo.add(pnlBoton, 0);
        pnlInfo.setLayout(new BorderLayout());
        pnlInfo.removeAll();
        
        JPanel pnlTopRight = new JPanel(new BorderLayout());
        pnlTopRight.add(pnlJugador2, BorderLayout.CENTER);
        
        JLabel lblCerrar = new JLabel("X  ");
        lblCerrar.setFont(new Font("Arial", Font.BOLD, 20));
        lblCerrar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblCerrar.setHorizontalAlignment(SwingConstants.RIGHT);
        lblCerrar.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                salirDeLaPartida();
            }
        });
        JButton btnCambiarVista = new JButton("Ver en 2D");
        btnCambiarVista.addActionListener(e -> {
            vista3D = !vista3D;
            ((CardLayout) pnlContenedorTablero.getLayout())
                    .show(pnlContenedorTablero, vista3D ? CARTA_3D : CARTA_2D);
            btnCambiarVista.setText(vista3D ? "Ver en 2D" : "Ver en 3D");
        });

        JPanel pnlBarraSuperior = new JPanel(new BorderLayout());
        JPanel pnlBotonesVista = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        pnlBotonesVista.add(btnCambiarVista);
        if (Sesion.esInvitado()) {
            // Sin sesión no hay menú: la personalización se abre desde aquí
            JButton btnPersonalizar = new JButton("Personalizar fichas");
            btnPersonalizar.addActionListener(e -> {
                new VistaPersonalizarFichas().mostrar();
                dispose();
            });
            pnlBotonesVista.add(btnPersonalizar);
        }
        pnlBarraSuperior.add(pnlBotonesVista, BorderLayout.WEST);
        pnlBarraSuperior.add(lblCerrar, BorderLayout.EAST);
        pnlTopRight.add(pnlBarraSuperior, BorderLayout.NORTH);

        pnlInfo.add(pnlTopRight, BorderLayout.NORTH);
        pnlInfo.add(pnlJugador1, BorderLayout.SOUTH);
        
        JPanel pnlExtra = new JPanel(new BorderLayout());
        pnlExtra.setBackground(Color.WHITE);
        pnlExtra.setBorder(BorderFactory.createTitledBorder("Historial de Movimientos"));
        
        modeloTablaMovimientos = new javax.swing.table.DefaultTableModel(new String[]{"Nº", "Jugador", "Pieza", "Movimiento"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tablaMovimientos = new JTable(modeloTablaMovimientos);
        tablaMovimientos.setFont(new Font("Roboto", Font.PLAIN, 12));
        tablaMovimientos.setRowHeight(20);
        tablaMovimientos.getColumnModel().getColumn(0).setPreferredWidth(35);
        tablaMovimientos.getColumnModel().getColumn(1).setPreferredWidth(90);
        tablaMovimientos.getColumnModel().getColumn(2).setPreferredWidth(90);
        tablaMovimientos.getColumnModel().getColumn(3).setPreferredWidth(100);
        
        JScrollPane scrollMovimientos = new JScrollPane(tablaMovimientos);
        scrollMovimientos.getViewport().setBackground(Color.WHITE);
        pnlExtra.add(scrollMovimientos, BorderLayout.CENTER);
        pnlInfo.add(pnlExtra, BorderLayout.CENTER);


        mainPanel.add(pnlInfo, gbc);
        this.setContentPane(mainPanel);
    }

    private JPanel crearPanelJugador(String nombre, String imgPath) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.setBorder(BorderFactory.createTitledBorder(nombre));
        panel.setBackground(Color.WHITE);
        panel.setPreferredSize(new Dimension(0, 150));
        
        JLabel lblAvatar = new JLabel();
        lblAvatar.setPreferredSize(new Dimension(50, 50));
        lblAvatar.setBorder(new LineBorder(Color.BLACK));
        lblAvatar.setText("IMG");
        
        JLabel lblNombre = new JLabel(nombre);
        lblNombre.setFont(new Font("Roboto", Font.BOLD, 16));
        
        panel.add(lblAvatar);
        panel.add(lblNombre);
        
        return panel;
    }

    private void inicializarTablero() {
        casillas = new JPanel[8][8];
        pnlTablero.removeAll();

        for (int fila = 0; fila < 8; fila++) {
            for (int col = 0; col < 8; col++) {
                JPanel casilla = new JPanel(new BorderLayout());
                if ((fila + col) % 2 == 0) {
                    casilla.setBackground(colorClaro);
                } else {
                    casilla.setBackground(colorOscuro);
                }
                
                final int r = fila;
                final int c = col;
                casilla.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        manejarClick(new Posicion(r, c));
                    }
                });
                
                casillas[fila][col] = casilla;
                pnlTablero.add(casilla);
            }
        }
    }

    private void actualizarTablero() {
        Tablero tablero = gestionarJuego.getTablero();
        
        java.util.List<Posicion> movimientosValidos = null;
        if (seleccionOrigen != null) {
            Pieza piezaSeleccionada = tablero.getPieza(seleccionOrigen);
            if (piezaSeleccionada != null) {
                movimientosValidos = piezaSeleccionada.getMovimientosPosibles(tablero);
            }
        }
        
        for (int fila = 0; fila < 8; fila++) {
            for (int col = 0; col < 8; col++) {
                JPanel casilla = casillas[fila][col];
                casilla.removeAll();
                
                if ((fila + col) % 2 == 0) {
                    casilla.setBackground(colorClaro);
                } else {
                    casilla.setBackground(colorOscuro);
                }
                
                Posicion posActual = new Posicion(fila, col);
                if (seleccionOrigen != null) {
                    if (posActual.equals(seleccionOrigen)) {
                        casilla.setBackground(new Color(186, 202, 68)); 
                    } else {
                        if (movimientosValidos != null && movimientosValidos.contains(posActual)) {
                             casilla.setBackground(new Color(214, 214, 189)); 
                        }
                    }
                }
                
                Pieza pieza = tablero.getPieza(posActual);
                if (pieza != null) {
                    String tipo = pieza.getTipo().toString().toLowerCase();
                    String color = (pieza.getColor() == dominio.enums.Color.BLANCO) ? "blanco" : "negro";
                    colocarPieza(casilla, tipo, color);
                }
                
                casilla.revalidate();
                casilla.repaint();
            }
        }
        AdaptadorTablero3D.sincronizar(tablero3D, tablero, seleccionOrigen, movimientosValidos);
        actualizarHistorialMovimientos();
        actualizarRetrocesos();
    }

    private void manejarClick(Posicion pos) {
        Tablero tablero = gestionarJuego.getTablero();
        Pieza piezaClickeada = tablero.getPieza(pos);
        
        if (esOnline) {
            dominio.enums.Color miColor = esCreador ? dominio.enums.Color.BLANCO : dominio.enums.Color.NEGRO;
            if (gestionarJuego.getTurnoActual() != miColor) {
                return;
            }
        }
        
        if (seleccionOrigen == null) {
            if (piezaClickeada != null && piezaClickeada.getColor() == gestionarJuego.getTurnoActual()) {
                seleccionOrigen = pos;
                actualizarTablero();
            }
        } else {
            if (pos.equals(seleccionOrigen)) {
                seleccionOrigen = null;
                actualizarTablero();
            } else {
                if (gestionarJuego.realizarMovimiento(seleccionOrigen, pos)) {
                    if (esOnline) {
                        sincronizarMovimientosOnline();
                    }
                    
                    seleccionOrigen = null;
                    actualizarTablero();
                    actualizarTurno();
                    verificarEstadoJuego();
                } else {
                    if (piezaClickeada != null && piezaClickeada.getColor() == gestionarJuego.getTurnoActual()) {
                        seleccionOrigen = pos;
                        actualizarTablero();
                    }
                }
            }
        }
    }

    private void sincronizarMovimientosOnline() {
        versionLocal++;   // una lectura pedida antes de este cambio ya no vale
        String movs = String.join(",", gestionarJuego.getPartidaActual().getMovimientos());
        String turno = gestionarJuego.getTurnoActual().toString();
        String idPartida = idPartidaOnline;
        // En segundo plano y en orden: se escribe antes que cualquier lectura pedida después
        Cargador.enFondo(() -> ServicioPartidaOnline.realizarMovimientoOnline(idPartida, movs, turno));
    }

    private JButton crearBotonRetroceso(dominio.enums.Color color) {
        JButton boton = new JButton();
        boton.addActionListener(e -> retrocederMovimiento(color));
        boton.setVisible(false);
        return boton;
    }

    private void retrocederMovimiento(dominio.enums.Color color) {
        if (!gestionarJuego.retrocederMovimiento(color)) return;

        if (esOnline) {
            sincronizarMovimientosOnline();
        }
        seleccionOrigen = null;
        actualizarTablero();
        actualizarTurno();
    }

    /**
     * El botón solo aparece en el panel del jugador que acaba de mover (y en online, solo si es el jugador local).
     */
    private void actualizarRetrocesos() {
        if (btnRetrocederBlancas == null) return;
        actualizarBotonRetroceso(btnRetrocederBlancas, dominio.enums.Color.BLANCO);
        actualizarBotonRetroceso(btnRetrocederNegras, dominio.enums.Color.NEGRO);
    }

    private void actualizarBotonRetroceso(JButton boton, dominio.enums.Color color) {
        boolean esJugadorLocal = !esOnline || color == (esCreador ? dominio.enums.Color.BLANCO : dominio.enums.Color.NEGRO);
        boton.setText("Regresar movimiento (" + gestionarJuego.getRetrocesosRestantes(color) + ")");
        boton.setVisible(esJugadorLocal && gestionarJuego.puedeRetroceder(color));
    }

    private void colocarPieza(JPanel casilla, String tipo, String color) {
        String ruta = "assets/piezas/" + tipo + "_" + color + ".png";
        JLabel lblPieza = new JLabel();
        lblPieza.setHorizontalAlignment(SwingConstants.CENTER);
        
        lblPieza.setSize(80, 80);
        ImageUtil.escalarImgMantenerProporcion(lblPieza, ruta);
        
        casilla.add(lblPieza, BorderLayout.CENTER);
    }
    
    public void mostrar() {
        this.setVisible(true);
    }

    /** Vuelve al menú; en modo invitado (sin sesión) no hay menú y se cierra el juego. */
    private void salirDeLaPartida() {
        if (Sesion.esInvitado()) {
            dispose();
            System.exit(0);
        }
        new VistaMenuPrincipal().mostrar();
        dispose();
    }

    /** Guarda las estadísticas (y cierra la partida online) en segundo plano y vuelve al menú. */
    private void guardarResultadoYVolver(String estadoOnline) {
        Usuario blancas = gestionarJuego.getPartidaActual().getJugadorBlancas();
        Usuario negras = gestionarJuego.getPartidaActual().getJugadorNegras();
        boolean online = esOnline;
        String idPartida = idPartidaOnline;
        Runnable volver = () -> {
            new VistaMenuPrincipal().mostrar();
            dispose();
        };
        Cargador.ejecutar(this, "Guardando resultado...", () -> {
            RepositorioUsuario repo = new RepositorioUsuarioMySQL();
            repo.actualizar(blancas);
            repo.actualizar(negras);
            if (online && estadoOnline != null) ServicioPartidaOnline.finalizarPartidaOnline(idPartida, estadoOnline);
            return null;
        }, r -> volver.run(), error -> {
            System.err.println("No se pudo guardar el resultado: " + error.getMessage());
            volver.run();
        });
    }

    private void actualizarTurno() {
        dominio.enums.Color turno = gestionarJuego.getTurnoActual();
        if (turno == dominio.enums.Color.BLANCO) {
            pnlJugador1.setBackground(new Color(220, 255, 220));
            pnlJugador2.setBackground(Color.WHITE);
        } else {
            pnlJugador1.setBackground(Color.WHITE);
            pnlJugador2.setBackground(new Color(220, 255, 220));
        }
    }

    private void verificarEstadoJuego() {
        dominio.enums.Color turnoActual = gestionarJuego.getTurnoActual();
        if (gestionarJuego.estaEnJaque(turnoActual)) {
            if (gestionarJuego.estaEnJaqueMate(turnoActual)) {
                JOptionPane.showMessageDialog(this, 
                    "¡JAQUE MATE! Ganaron las " + (turnoActual == dominio.enums.Color.BLANCO ? "Negras" : "Blancas"), 
                    "Fin del Juego", 
                    JOptionPane.INFORMATION_MESSAGE);
                
                if (timerSincronizacion != null) {
                    timerSincronizacion.stop();
                }
                
                Usuario ganador = (turnoActual == dominio.enums.Color.BLANCO) ? 
                    gestionarJuego.getPartidaActual().getJugadorNegras() : 
                    gestionarJuego.getPartidaActual().getJugadorBlancas();
                
                gestionarJuego.getPartidaActual().finalizarPartida(ganador);

                if (Sesion.esInvitado()) {
                    // Sin sesión no se guardan estadísticas: se empieza una partida nueva
                    abrirLocal(this);
                    return;
                }

                String estadoFinal = (turnoActual == dominio.enums.Color.BLANCO) ? "FINALIZADA_NEGRAS" : "FINALIZADA_BLANCAS";
                guardarResultadoYVolver(estadoFinal);
            } else {
                System.out.println("Estas en jaque");
                JOptionPane.showMessageDialog(this, 
                    "¡ESTÁS EN JAQUE!", 
                    "Alerta", 
                    JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    private void iniciarSincronizacionOnline() {
        String miUsuario = Sesion.usuario().getNombreUsuario();
        String idPartida = idPartidaOnline;
        timerSincronizacion = new Timer(1000, e -> {
            if (!esOnline || sincronizando) return;
            sincronizando = true;
            int version = versionLocal;
            // La consulta va en segundo plano: si el servidor tarda, el tablero no se traba
            Cargador.enFondo(() -> {
                ServicioPartidaOnline.actualizarAcceso(miUsuario);
                return ServicioPartidaOnline.obtenerPartida(idPartida);
            }, partida -> {
                sincronizando = false;
                // Se descarta si la ventana se cerró o si hubo un cambio local mientras llegaba
                if (!isDisplayable() || version != versionLocal || !timerSincronizacion.isRunning()) return;
                procesarPartidaOnline(partida);
            }, error -> sincronizando = false);
        });
        timerSincronizacion.start();

        // Si por latencia llegan varios movimientos juntos, se aplican de a uno para que se vean en el tablero y en la tabla
        timerAplicarPendientes = new Timer(500, e -> aplicarSiguientePendiente());
        timerAplicarPendientes.start();
    }

    /** Aplica en el tablero lo que trajo la consulta a la BD (en el hilo de Swing). */
    private void procesarPartidaOnline(ServicioPartidaOnline.PartidaOnlineInfo partida) {
            if (partida == null) return;

            if ("ABANDONADA".equals(partida.estado)) {
                timerSincronizacion.stop();
                JOptionPane.showMessageDialog(this, "El oponente abandonó la partida.", "Partida Terminada", JOptionPane.INFORMATION_MESSAGE);
                new VistaMenuPrincipal().mostrar();
                dispose();
                return;
            }
            
            dominio.enums.Color colorLocal = esCreador ? dominio.enums.Color.BLANCO : dominio.enums.Color.NEGRO;
            dominio.enums.Color colorOponente = esCreador ? dominio.enums.Color.NEGRO : dominio.enums.Color.BLANCO;

            String movsDB = partida.movimientos;
            int movesDBSize = (movsDB == null || movsDB.trim().isEmpty()) ? 0 : movsDB.split(",").length;

            // El oponente regresó su último movimiento
            if (movesDBSize < gestionarJuego.getPartidaActual().getHistorial().getTamanio()) {
                movimientosPendientes.vaciar();
                if (gestionarJuego.retrocederMovimiento(colorOponente)) {
                    seleccionOrigen = null;
                    actualizarTablero();
                    actualizarTurno();
                }
                return;
            }

            if (gestionarJuego.getTurnoActual() != colorLocal) {
                if (movesDBSize > 0) {
                    String[] moves = movsDB.split(",");
                    int localMovesSize = gestionarJuego.getPartidaActual().getHistorial().getTamanio();

                    // La BD es la fuente de verdad: la cola se reconstruye con lo que falta aplicar,
                    // asi un movimiento que el oponente retrocedio antes de aplicarse desaparece de la cola
                    if (moves.length > localMovesSize || !movimientosPendientes.estaVacia()) {
                        movimientosPendientes.vaciar();
                        for (int i = localMovesSize; i < moves.length; i++) {
                            String nextMove = moves[i];
                            if (nextMove.contains("-")) {
                                String[] parts = nextMove.split("-");
                                movimientosPendientes.encolar(new NodoMovimientoPendiente(new Posicion(parts[0]), new Posicion(parts[1])));
                            }
                        }
                        actualizarHistorialMovimientos();
                    }
                }
            }
    }

    private void aplicarSiguientePendiente() {
        NodoMovimientoPendiente siguiente = movimientosPendientes.desencolar();
        if (siguiente == null) return;
        versionLocal++;

        if (gestionarJuego.realizarMovimiento(siguiente.getOrigen(), siguiente.getDestino())) {
            actualizarTablero();
            actualizarTurno();
            verificarEstadoJuegoSilencioso();
        } else {
            actualizarHistorialMovimientos();
        }
    }

    private void verificarEstadoJuegoSilencioso() {
        dominio.enums.Color turnoActual = gestionarJuego.getTurnoActual();
        if (gestionarJuego.estaEnJaque(turnoActual)) {
            if (gestionarJuego.estaEnJaqueMate(turnoActual)) {
                JOptionPane.showMessageDialog(this, 
                    "¡JAQUE MATE! Ganaron las " + (turnoActual == dominio.enums.Color.BLANCO ? "Negras" : "Blancas"), 
                    "Fin del Juego", 
                    JOptionPane.INFORMATION_MESSAGE);
                
                if (timerSincronizacion != null) {
                    timerSincronizacion.stop();
                }
                
                Usuario ganador = (turnoActual == dominio.enums.Color.BLANCO) ? 
                    gestionarJuego.getPartidaActual().getJugadorNegras() : 
                    gestionarJuego.getPartidaActual().getJugadorBlancas();
                
                gestionarJuego.getPartidaActual().finalizarPartida(ganador);
                guardarResultadoYVolver(null);
            }
        }
    }

    @Override
    public void dispose() {
        if (timerSincronizacion != null) {
            timerSincronizacion.stop();
        }
        if (timerAplicarPendientes != null) {
            timerAplicarPendientes.stop();
        }
        if (esOnline) {
            // En segundo plano para que cerrar la ventana sea inmediato
            String idPartida = idPartidaOnline;
            Cargador.enFondo(() -> {
                ServicioPartidaOnline.PartidaOnlineInfo partida = ServicioPartidaOnline.obtenerPartida(idPartida);
                if (partida != null && "EN_PROGRESO".equals(partida.estado)) {
                    ServicioPartidaOnline.finalizarPartidaOnline(idPartida, "ABANDONADA");
                }
            });
        }
        super.dispose();
    }

    private void actualizarNombresJugadores() {
        Usuario uBlancas = gestionarJuego.getPartidaActual().getJugadorBlancas();
        Usuario uNegras = gestionarJuego.getPartidaActual().getJugadorNegras();
        
        String nombreBlancas = uBlancas != null ? uBlancas.getNombreUsuario() : "Blancas";
        String nombreNegras = uNegras != null ? uNegras.getNombreUsuario() : "Negras";
        
        pnlJugador1.setBorder(BorderFactory.createTitledBorder(nombreBlancas + " (Blancas)"));
        pnlJugador2.setBorder(BorderFactory.createTitledBorder(nombreNegras + " (Negras)"));
        
        for (Component c : pnlJugador1.getComponents()) {
            if (c instanceof JLabel && !"IMG".equals(((JLabel) c).getText())) {
                ((JLabel) c).setText(nombreBlancas);
            }
        }
        for (Component c : pnlJugador2.getComponents()) {
            if (c instanceof JLabel && !"IMG".equals(((JLabel) c).getText())) {
                ((JLabel) c).setText(nombreNegras);
            }
        }
    }

    private String traducirTipoPieza(dominio.enums.TipoPieza tipo) {
        switch (tipo) {
            case PEON: return "Peón";
            case TORRE: return "Torre";
            case CABALLO: return "Caballo";
            case ALFIL: return "Alfil";
            case REINA: return "Reina";
            case REY: return "Rey";
            default: return tipo.toString();
        }
    }

    private void actualizarHistorialMovimientos() {
        if (modeloTablaMovimientos == null) return;
        modeloTablaMovimientos.setRowCount(0);

        // Una fila por nodo: cada NodoMovimiento es un solo movimiento (de blancas o de negras)
        NodoMovimiento actual = gestionarJuego.getPartidaActual().getHistorial().getCabeza();
        int numMovimiento = 1;
        while (actual != null) {
            String jugador = actual.getColor() == dominio.enums.Color.BLANCO ? "Blancas" : "Negras";
            String pieza = traducirTipoPieza(actual.getPiezaMovida().getTipo());
            modeloTablaMovimientos.addRow(new Object[]{numMovimiento, jugador, pieza, actual.toNotacion()});
            numMovimiento++;
            actual = actual.getSiguiente();
        }

        // Movimientos recibidos que esperan en la cola: los de indice par (desde 0) son de blancas
        NodoMovimientoPendiente pendiente = movimientosPendientes.getFrente();
        while (pendiente != null) {
            String jugador = (numMovimiento - 1) % 2 == 0 ? "Blancas" : "Negras";
            modeloTablaMovimientos.addRow(new Object[]{numMovimiento, jugador, "Pendiente", pendiente.toNotacion()});
            numMovimiento++;
            pendiente = pendiente.getSiguiente();
        }

        int ultimaFila = modeloTablaMovimientos.getRowCount() - 1;
        if (ultimaFila >= 0) {
            tablaMovimientos.scrollRectToVisible(tablaMovimientos.getCellRect(ultimaFila, 0, true));
        }
    }
}
