package shared.utils;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.lang.ref.SoftReference;
import java.net.URL;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JLabel;

/**
 * Carga y escala imágenes para etiquetas, con caché en memoria.
 *
 * <ul>
 *   <li><b>Imágenes ya escaladas</b>: se guardan por ruta y tamaño (como mucho {@value #MAX_ESCALADAS}).
 *       Son pequeñas (p. ej. las 12 piezas del tablero 2D a 80×80) y se piden muchas veces.</li>
 *   <li><b>Originales</b>: se guardan con {@link SoftReference}; si falta memoria, Java las libera
 *       y se vuelven a leer del disco cuando hagan falta.</li>
 * </ul>
 *
 * El escalado se hace con {@link Graphics2D} (interpolación bilineal, en varios pasos si se reduce
 * mucho), que es bastante más rápido que {@code Image.getScaledInstance(SCALE_SMOOTH)}.
 */
public class ImageUtil {

    private static final int MAX_ESCALADAS = 64;

    private static final Map<String, SoftReference<BufferedImage>> ORIGINALES = new LinkedHashMap<>();
    private static final Map<String, ImageIcon> ESCALADAS = new LinkedHashMap<>(32, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, ImageIcon> mayor) {
            return size() > MAX_ESCALADAS;
        }
    };

    public static void escalarImg(JLabel label, String rutaImagen) {
        try {
            BufferedImage original = cargarImagen(rutaImagen);
            if (original == null) {
                System.err.println("Imagen no encontrada: " + rutaImagen);
                return;
            }

            int ancholabel = label.getWidth();
            int altolabel = label.getHeight();

            if (ancholabel == 0 || altolabel == 0) {
                ancholabel = label.getPreferredSize().width;
                altolabel = label.getPreferredSize().height;
            }

            if (ancholabel > 0 && altolabel > 0) {
                label.setIcon(icono(rutaImagen, original, ancholabel, altolabel));
            } else {
                label.setIcon(new ImageIcon(original));
            }
        } catch (Exception e) {
            System.err.println("Error al escalar la imagen: " + e.getMessage());
            label.setText("Error Imagen");
        }
    }

    public static void escalarImgPorAltoYCentrar(JLabel label, String rutaImagen) {
        try {
            BufferedImage original = requerida(rutaImagen);
            int altoLabel = label.getHeight();

            double factorEscala = (double) altoLabel / original.getHeight();
            int nuevoAncho = (int) (original.getWidth() * factorEscala);

            label.setHorizontalAlignment(JLabel.CENTER);
            label.setIcon(icono(rutaImagen, original, nuevoAncho, altoLabel));
        } catch (Exception e) {
            System.err.println("Error al escalar la imagen: " + e.getMessage());
            label.setText("Error Imagen");
        }
    }

    public static void escalarImgMantenerProporcion(JLabel label, String rutaImagen) {
        try {
            BufferedImage original = requerida(rutaImagen);

            int anchoLabel = label.getWidth();
            int altoLabel = label.getHeight();

            double factorEscalaAncho = (double) anchoLabel / original.getWidth();
            double factorEscalaAlto = (double) altoLabel / original.getHeight();
            double factorFinal = Math.min(factorEscalaAncho, factorEscalaAlto);

            int nuevoAncho = (int) (original.getWidth() * factorFinal);
            int nuevoAlto = (int) (original.getHeight() * factorFinal);

            label.setHorizontalAlignment(JLabel.CENTER);
            label.setVerticalAlignment(JLabel.CENTER);
            label.setIcon(icono(rutaImagen, original, nuevoAncho, nuevoAlto));
        } catch (Exception e) {
            System.err.println("Error al escalar la imagen: " + e.getMessage());
            label.setText("Error Imagen");
        }
    }

    // ------------------------------------------------------------------ Caché

    private static ImageIcon icono(String ruta, BufferedImage original, int ancho, int alto) {
        if (ancho <= 0 || alto <= 0) throw new IllegalArgumentException("tamaño no válido: " + ancho + "x" + alto);
        String clave = ruta + "@" + ancho + "x" + alto;
        synchronized (ESCALADAS) {
            ImageIcon guardado = ESCALADAS.get(clave);
            if (guardado != null) return guardado;
        }
        ImageIcon nuevo = new ImageIcon(escalar(original, ancho, alto));
        synchronized (ESCALADAS) {
            ESCALADAS.put(clave, nuevo);
        }
        return nuevo;
    }

    private static BufferedImage requerida(String ruta) throws IOException {
        BufferedImage img = cargarImagen(ruta);
        if (img == null) throw new IOException("Imagen no encontrada: " + ruta);
        return img;
    }

    private static BufferedImage cargarImagen(String rutaImagen) throws IOException {
        synchronized (ORIGINALES) {
            SoftReference<BufferedImage> ref = ORIGINALES.get(rutaImagen);
            BufferedImage guardada = ref == null ? null : ref.get();
            if (guardada != null) return guardada;
        }
        BufferedImage leida = leer(rutaImagen);
        if (leida != null) {
            synchronized (ORIGINALES) {
                ORIGINALES.put(rutaImagen, new SoftReference<>(leida));
            }
        }
        return leida;
    }

    /** Busca la imagen en el classpath y, si no está, en la carpeta resources/ o en la ruta tal cual. */
    private static BufferedImage leer(String rutaImagen) throws IOException {
        URL imageUrl = ImageUtil.class.getResource(rutaImagen);
        if (imageUrl == null && !rutaImagen.startsWith("/")) {
            imageUrl = ImageUtil.class.getResource("/" + rutaImagen);
        }
        if (imageUrl != null) return ImageIO.read(imageUrl);

        String cleanPath = rutaImagen.startsWith("/") ? rutaImagen.substring(1) : rutaImagen;
        File f = new File("resources/" + cleanPath);
        if (f.exists()) return ImageIO.read(f);
        f = new File(cleanPath);
        if (f.exists()) return ImageIO.read(f);
        return null;
    }

    /** Escalado bilineal; al reducir a menos de la mitad se hace en pasos para que no pierda calidad. */
    private static BufferedImage escalar(BufferedImage origen, int ancho, int alto) {
        BufferedImage actual = origen;
        int w = origen.getWidth(), h = origen.getHeight();
        do {
            w = w / 2 >= ancho ? w / 2 : ancho;
            h = h / 2 >= alto ? h / 2 : alto;
            BufferedImage paso = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = paso.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(actual, 0, 0, w, h, null);
            g.dispose();
            actual = paso;
        } while (w != ancho || h != alto);
        return actual;
    }
}
