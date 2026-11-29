package infraestructura.almacenamiento;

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
 * <p>Cada archivo se llama {@code <usuario>__<TIPO>.obj}: el nombre del archivo garantiza que
 * cada usuario tenga como máximo un diseño por ficha (guardar otro lo reemplaza) y que el
 * juego solo cargue los diseños de quien inició sesión.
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
    public void guardar(String nombreUsuario, TipoPieza tipo, String contenidoObj) {
        try {
            Files.createDirectories(carpeta);
            Path destino = archivo(nombreUsuario, tipo);
            // Se escribe a un temporal y luego se reemplaza: nunca queda un archivo a medias
            Path temporal = Files.createTempFile(carpeta, "tmp-", EXTENSION);
            Files.writeString(temporal, contenidoObj, StandardCharsets.UTF_8);
            Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar el diseño en " + carpeta, e);
        }
    }

    @Override
    public boolean eliminar(String nombreUsuario, TipoPieza tipo) {
        try {
            return Files.deleteIfExists(archivo(nombreUsuario, tipo));
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo eliminar el diseño", e);
        }
    }

    @Override
    public Map<TipoPieza, String> obtenerDisenos(String nombreUsuario) {
        Map<TipoPieza, String> disenos = new EnumMap<>(TipoPieza.class);
        for (TipoPieza tipo : TipoPieza.values()) {
            Path f = archivo(nombreUsuario, tipo);
            if (Files.isRegularFile(f)) {
                try {
                    disenos.put(tipo, Files.readString(f, StandardCharsets.UTF_8));
                } catch (IOException e) {
                    System.err.println("No se pudo leer el diseño " + f + ": " + e.getMessage());
                }
            }
        }
        return disenos;
    }

    @Override
    public String ubicacion() { return carpeta.toString(); }

    public Path getCarpeta() { return carpeta; }

    /**
     * {@code <usuario-saneado>-<hash>__<TIPO>.obj}. El hash evita que dos usuarios con nombres
     * parecidos (p. ej. "ana.p" y "ana_p") compartan archivo.
     */
    private Path archivo(String nombreUsuario, TipoPieza tipo) {
        if (nombreUsuario == null || nombreUsuario.isBlank())
            throw new IllegalArgumentException("Se necesita un usuario con sesión iniciada");
        String saneado = nombreUsuario.replaceAll("[^A-Za-z0-9_-]", "_");
        if (saneado.length() > 40) saneado = saneado.substring(0, 40);
        return carpeta.resolve(saneado + "-" + hash(nombreUsuario) + SEPARADOR + tipo.name() + EXTENSION);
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
