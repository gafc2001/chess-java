package shared.utils;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.awt.Toolkit;

/**
 * Efectos de sonido generados por código (no hay archivos de audio que distribuir).
 * Se reproducen en un hilo aparte para no trabar la interfaz.
 */
public final class Sonidos {

    private static final float FRECUENCIA_MUESTREO = 22050f;

    private Sonidos() { }

    /** Arpegio ascendente estilo 8 bits para el código secreto. Si no hay audio, suena el pitido del sistema. */
    public static void reproducirDesbloqueo() {
        // Notas (Hz) y duración (ms): do-mi-sol-do arriba, y un acorde final más largo
        double[][] notas = {
                {523.25, 90}, {659.25, 90}, {783.99, 90}, {1046.50, 90},
                {783.99, 90}, {1046.50, 90}, {1318.51, 320}};
        Thread hilo = new Thread(() -> tocar(notas), "sonido-desbloqueo");
        hilo.setDaemon(true);
        hilo.start();
    }

    private static void tocar(double[][] notas) {
        AudioFormat formato = new AudioFormat(FRECUENCIA_MUESTREO, 8, 1, true, false);
        try (SourceDataLine linea = AudioSystem.getSourceDataLine(formato)) {
            linea.open(formato);
            linea.start();
            for (double[] nota : notas) {
                byte[] muestras = ondaCuadrada(nota[0], (int) nota[1]);
                linea.write(muestras, 0, muestras.length);
            }
            linea.drain();
        } catch (Exception | LinkageError e) {
            Toolkit.getDefaultToolkit().beep();
        }
    }

    /** Onda cuadrada con un desvanecido corto al final (evita el "clic" entre notas). */
    private static byte[] ondaCuadrada(double hz, int ms) {
        int n = (int) (FRECUENCIA_MUESTREO * ms / 1000);
        byte[] b = new byte[n];
        double periodo = FRECUENCIA_MUESTREO / hz;
        for (int i = 0; i < n; i++) {
            double volumen = 0.35 * Math.min(1.0, (n - i) / (FRECUENCIA_MUESTREO * 0.03));
            b[i] = (byte) ((i % periodo < periodo / 2 ? 1 : -1) * 127 * volumen);
        }
        return b;
    }
}
