package presentacion.carga;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Component;
import java.awt.Window;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Ejecuta trabajo lento (base de datos, lectura de modelos) fuera del hilo de la interfaz.
 *
 * <p>Todas las tareas van a UN solo hilo en segundo plano, en el orden en que se piden. Así las
 * consultas a la base de datos nunca se cruzan entre sí (la conexión es una sola) y una escritura
 * pedida antes que una lectura siempre se ejecuta antes.
 *
 * <ul>
 *   <li>{@link #ejecutar}: muestra una {@link PantallaCarga} si la tarea tarda más de
 *       {@value #RETARDO_MS} ms (así las cargas rápidas no parpadean).</li>
 *   <li>{@link #enFondo}: sin pantalla, para consultas periódicas y escrituras.</li>
 * </ul>
 *
 * El resultado se entrega siempre en el hilo de Swing, listo para tocar la interfaz.
 */
public final class Cargador {

    private static final int RETARDO_MS = 200;

    private static final ExecutorService HILO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "tareas-fondo");
        t.setDaemon(true);
        return t;
    });

    /** Hay una carga con pantalla en curso: se ignoran clics repetidos hasta que termine. */
    private static boolean ocupado;

    private Cargador() { }

    /** Igual que {@link #ejecutar(Component, String, Callable, Consumer, Consumer)}; un fallo se muestra en un mensaje. */
    public static <T> void ejecutar(Component padre, String mensaje, Callable<T> tarea, Consumer<T> alTerminar) {
        ejecutar(padre, mensaje, tarea, alTerminar, error -> JOptionPane.showMessageDialog(padre,
                "Ocurrió un error: " + error.getMessage(), "Error", JOptionPane.ERROR_MESSAGE));
    }

    /**
     * Ejecuta {@code tarea} en segundo plano con pantalla de carga y luego {@code alTerminar}
     * (o {@code alFallar}) en el hilo de Swing. Debe llamarse desde el hilo de Swing.
     */
    public static <T> void ejecutar(Component padre, String mensaje, Callable<T> tarea,
                                    Consumer<T> alTerminar, Consumer<Exception> alFallar) {
        if (ocupado) return;
        ocupado = true;
        Window ventana = padre == null ? null
                : padre instanceof Window w ? w : SwingUtilities.getWindowAncestor(padre);

        PantallaCarga[] pantalla = new PantallaCarga[1];
        boolean[] terminado = new boolean[1];
        Timer mostrar = new Timer(RETARDO_MS, e -> {
            if (terminado[0]) return;
            pantalla[0] = new PantallaCarga(ventana, mensaje);
            pantalla[0].setVisible(true);       // modal: vuelve cuando se cierra
        });
        mostrar.setRepeats(false);
        mostrar.start();

        enFondo(tarea, resultado -> {
            cerrar(mostrar, pantalla, terminado);
            alTerminar.accept(resultado);
        }, error -> {
            cerrar(mostrar, pantalla, terminado);
            alFallar.accept(error);
        });
    }

    private static void cerrar(Timer mostrar, PantallaCarga[] pantalla, boolean[] terminado) {
        terminado[0] = true;
        mostrar.stop();
        if (pantalla[0] != null) pantalla[0].dispose();
        ocupado = false;
    }

    /** Ejecuta {@code tarea} en segundo plano, sin pantalla; un fallo solo se registra en consola. */
    public static <T> void enFondo(Callable<T> tarea, Consumer<T> alTerminar) {
        enFondo(tarea, alTerminar, error -> System.err.println("Tarea en segundo plano fallida: " + error));
    }

    public static <T> void enFondo(Callable<T> tarea, Consumer<T> alTerminar, Consumer<Exception> alFallar) {
        HILO.execute(() -> {
            try {
                T resultado = tarea.call();
                SwingUtilities.invokeLater(() -> alTerminar.accept(resultado));
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> alFallar.accept(e));
            }
        });
    }

    /** Ejecuta {@code accion} en segundo plano sin esperar respuesta (p. ej. una escritura en la BD). */
    public static void enFondo(Runnable accion) {
        enFondo(() -> { accion.run(); return null; }, r -> { });
    }
}
