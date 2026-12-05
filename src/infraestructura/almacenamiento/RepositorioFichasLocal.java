package infraestructura.almacenamiento;

import dominio.enums.Color;
import dominio.enums.TipoPieza;
import dominio.puertos.RepositorioFichasPersonalizadas;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.Map;

/**
 * Guarda los diseños 3D en UNA sola carpeta local, {@code fichas3d/}, junto al juego.
 *
 * <p>Cada archivo se llama {@code <usuario>__<BANDO>_<TIPO>.obj}: el nombre del archivo garantiza
 * que cada usuario tenga como máximo un diseño por bando y ficha (guardar otro lo reemplaza) y
 * que el juego solo cargue los diseños de quien inició sesión. Los archivos del formato anterior
 * ({@code <usuario>__<TIPO>.obj}) valen para ambos bandos y se separan al primer cambio.
 *
 * <p>La carpeta puede cambiarse con la propiedad del sistema {@code chess.fichas3d.dir}.
 */
public class RepositorioFichasLocal implements RepositorioFichasPersonalizadas {

    public static final String NOMBRE_CARPETA = "fichas3d";
    private static final String SEPARADOR = "__";
    private static final String EXTENSION = ".obj";

    private final Path carpeta;

    public RepositorioFichasLocal() {
        this(Path.of(System.getProperty("chess.fichas3d.dir",
                Path.of(System.getProperty("user.dir"), NOMBRE_CARPETA).toString())));
    }

    public RepositorioFichasLocal(Path carpeta) {
        this.carpeta = carpeta.toAbsolutePath().normalize();
    }

    @Override
    public void guardar(String nombreUsuario, Color color, TipoPieza tipo, String contenidoObj) {
        try {
            migrarLegado(nombreUsuario, tipo);
            escribir(archivo(nombreUsuario, color, tipo), contenidoObj);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar el diseño en " + carpeta, e);
        }
    }

    @Override
    public boolean eliminar(String nombreUsuario, Color color, TipoPieza tipo) {
        try {
            migrarLegado(nombreUsuario, tipo);
            return Files.deleteIfExists(archivo(nombreUsuario, color, tipo));
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo eliminar el diseño", e);
        }
    }

    @Override
    public Map<Color, Map<TipoPieza, String>> obtenerDisenos(String nombreUsuario) {
        Map<Color, Map<TipoPieza, String>> disenos = new EnumMap<>(Color.class);
        for (Color color : Color.values()) {
            Map<TipoPieza, String> delBando = new EnumMap<>(TipoPieza.class);
            for (TipoPieza tipo : TipoPieza.values()) {
                Path f = archivo(nombreUsuario, color, tipo);
                // Un diseño guardado antes de separar por bando vale para los dos
                if (!Files.isRegularFile(f)) f = archivoLegado(nombreUsuario, tipo);
                if (!Files.isRegularFile(f)) continue;
                try {
                    delBando.put(tipo, Files.readString(f, StandardCharsets.UTF_8));
                } catch (IOException e) {
                    System.err.println("No se pudo leer el diseño " + f + ": " + e.getMessage());
                }
            }
            if (!delBando.isEmpty()) disenos.put(color, delBando);
        }
        return disenos;
    }

    @Override
    public String ubicacion() { return carpeta.toString(); }

    public Path getCarpeta() { return carpeta; }

    /**
     * Pasa un diseño del formato anterior ({@code __<TIPO>.obj}, válido para ambos bandos) a un
     * archivo por bando, sin pisar los que ya existan, y borra el anterior. Así quitar o cambiar
     * el diseño de un bando no afecta al otro.
     */
    private void migrarLegado(String nombreUsuario, TipoPieza tipo) throws IOException {
        Path legado = archivoLegado(nombreUsuario, tipo);
        if (!Files.isRegularFile(legado)) return;
        String contenido = Files.readString(legado, StandardCharsets.UTF_8);
        for (Color color : Color.values()) {
            Path destino = archivo(nombreUsuario, color, tipo);
            if (!Files.exists(destino)) escribir(destino, contenido);
        }
        Files.delete(legado);
    }

    /** Se escribe a un temporal y luego se reemplaza: nunca queda un archivo a medias. */
    private void escribir(Path destino, String contenido) throws IOException {
        Files.createDirectories(carpeta);
        Path temporal = Files.createTempFile(carpeta, "tmp-", EXTENSION);
        Files.writeString(temporal, contenido, StandardCharsets.UTF_8);
        Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /** {@code <usuario-saneado>-<hash>__<BANDO>_<TIPO>.obj}, p. ej. {@code ana-1a2b3c4d__NEGRO_REY.obj}. */
    private Path archivo(String nombreUsuario, Color color, TipoPieza tipo) {
        return carpeta.resolve(prefijo(nombreUsuario) + color.name() + "_" + tipo.name() + EXTENSION);
    }

    /** Formato anterior a separar por bando: {@code <usuario-saneado>-<hash>__<TIPO>.obj}. */
    private Path archivoLegado(String nombreUsuario, TipoPieza tipo) {
        return carpeta.resolve(prefijo(nombreUsuario) + tipo.name() + EXTENSION);
    }

    /**
     * {@code <usuario-saneado>-<hash>__}. El hash evita que dos usuarios con nombres parecidos
     * (p. ej. "ana.p" y "ana_p") compartan archivo.
     */
    private String prefijo(String nombreUsuario) {
        if (nombreUsuario == null || nombreUsuario.isBlank())
            throw new IllegalArgumentException("Se necesita un usuario con sesión iniciada");
        String saneado = nombreUsuario.replaceAll("[^A-Za-z0-9_-]", "_");
        if (saneado.length() > 40) saneado = saneado.substring(0, 40);
        return saneado + "-" + hash(nombreUsuario) + SEPARADOR;
    }

    private static String hash(String s) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d, 0, 4);
        } catch (NoSuchAlgorithmException e) {
            return Integer.toHexString(s.hashCode());
        }
    }
}
