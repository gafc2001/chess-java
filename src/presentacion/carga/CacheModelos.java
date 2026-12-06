package presentacion.carga;

import chess3d.Board3DService;
import chess3d.geometry.Mesh;
import aplicacion.casosuso.PersonalizarFichas;
import dominio.enums.Color;
import dominio.enums.TipoPieza;
import dominio.modelos.Usuario;
import infraestructura.almacenamiento.RepositorioFichasLocal;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Guarda en memoria los modelos 3D ya procesados para no leerlos ni simplificarlos otra vez.
 *
 * <p>Procesar un .obj (simplificar, poner de pie, centrar) es lo más lento de abrir una partida.
 * Aquí se hace una sola vez por diseño: las partidas siguientes lo toman de la memoria.
 *
 * <ul>
 *   <li>La clave es la huella SHA-256 del contenido: si el usuario cambia un diseño, la huella
 *       cambia y se procesa el nuevo, sin tener que avisar a la caché.</li>
 *   <li>Como mucho guarda {@value #MAXIMO} modelos (los usados hace más tiempo se descartan).
 *       12 modelos de ≤900 caras ocupan unos pocos MB.</li>
 * </ul>
 */
public final class CacheModelos {

    /** 6 fichas × 2 bandos, más margen para cambiar de set sin reprocesar. */
    private static final int MAXIMO = 24;

    private static final Map<String, Mesh> MODELOS = new LinkedHashMap<>(32, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Mesh> mayor) {
            return size() > MAXIMO;
        }
    };

    /** Hilo propio y de baja prioridad: la precarga no retrasa las consultas a la base de datos. */
    private static final ExecutorService PRECARGA = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "precarga-modelos");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });

    private CacheModelos() { }

    /** Modelo procesado a partir de su texto OBJ; solo lo procesa la primera vez. */
    public static Mesh modelo(String contenidoObj) throws IOException {
        String clave = huella(contenidoObj);
        synchronized (MODELOS) {
            Mesh guardado = MODELOS.get(clave);
            if (guardado != null) return guardado;
        }
        Mesh nuevo = Board3DService.importModel(contenidoObj);   // fuera del candado: es lo lento
        synchronized (MODELOS) {
            MODELOS.put(clave, nuevo);
        }
        return nuevo;
    }

    /**
     * Registra un modelo que ya se procesó en otro lado (p. ej. al importar un .obj), junto al texto
     * con el que se guardó: así la próxima partida no tiene que volver a procesarlo.
     */
    public static void recordar(String contenidoObj, Mesh modelo) {
        String clave = huella(contenidoObj);
        synchronized (MODELOS) {
            MODELOS.put(clave, modelo);
        }
    }

    /**
     * Diseños del usuario ya procesados: bando → (tipo → modelo). Un diseño dañado se omite y esa
     * ficha conserva el diseño predeterminado. Lee del disco: llamarlo fuera del hilo de Swing.
     */
    public static Map<Color, Map<TipoPieza, Mesh>> disenosDe(Usuario usuario) {
        Map<Color, Map<TipoPieza, String>> textos =
                new PersonalizarFichas(new RepositorioFichasLocal()).obtenerDisenos(usuario);
        Map<Color, Map<TipoPieza, Mesh>> modelos = new EnumMap<>(Color.class);
        for (Map.Entry<Color, Map<TipoPieza, String>> bando : textos.entrySet()) {
            Map<TipoPieza, Mesh> delBando = new EnumMap<>(TipoPieza.class);
            for (Map.Entry<TipoPieza, String> e : bando.getValue().entrySet()) {
                try {
                    delBando.put(e.getKey(), modelo(e.getValue()));
                } catch (IOException | RuntimeException ex) {
                    System.err.println("Diseño de " + e.getKey() + " (" + bando.getKey() + ") ignorado: " + ex.getMessage());
                }
            }
            if (!delBando.isEmpty()) modelos.put(bando.getKey(), delBando);
        }
        return modelos;
    }

    /** Procesa en segundo plano los diseños del usuario, para que la partida abra al instante. */
    public static void precargar(Usuario usuario) {
        if (usuario == null) return;
        PRECARGA.execute(() -> {
            try {
                disenosDe(usuario);
            } catch (RuntimeException e) {
                System.err.println("No se pudieron precargar los diseños: " + e.getMessage());
            }
        });
    }

    private static String huella(String texto) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(texto.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(h);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);   // SHA-256 siempre existe en Java
        }
    }
}
