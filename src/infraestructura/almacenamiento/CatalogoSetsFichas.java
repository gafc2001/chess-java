package infraestructura.almacenamiento;

import dominio.enums.TipoPieza;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Sets de fichas 3D listos para usar: cada subcarpeta de {@code resources/modelos_ejemplo/} es un set.
 *
 * <p>Cada .obj se asigna a la ficha cuyo nombre aparece en el archivo, separado por {@code _} o
 * {@code -} (p. ej. {@code inca_peon_guerrero.obj} → peón).
 *
 * <p>La carpeta puede cambiarse con la propiedad del sistema {@code chess.sets3d.dir}.
 */
public class CatalogoSetsFichas {

    public static final String CARPETA_PREDETERMINADA = "resources/modelos_ejemplo";
    private static final String EXTENSION = ".obj";
    /** Prefijo de las carpetas de sets secretos: no aparecen en {@link #sets()}. */
    public static final String PREFIJO_OCULTO = "_";
    /** Set secreto que se desbloquea con el código Konami en "Personalizar fichas". */
    public static final String SET_GALACTICO = "_galactico";

    /** {@code true} si el set existe y trae al menos un diseño reconocido (también para sets secretos). */
    public boolean existe(String set) {
        Path dir = carpeta.resolve(set).normalize();
        return dir.startsWith(carpeta) && Files.isDirectory(dir) && !archivos(dir).isEmpty();
    }

    private final Path carpeta;

    public CatalogoSetsFichas() {
        this(Path.of(System.getProperty("chess.sets3d.dir",
                Path.of(System.getProperty("user.dir"), CARPETA_PREDETERMINADA).toString())));
    }

    public CatalogoSetsFichas(Path carpeta) {
        this.carpeta = carpeta.toAbsolutePath().normalize();
    }

    /**
     * Nombres de los sets disponibles (subcarpetas con al menos un diseño reconocido), en orden alfabético.
     * Las carpetas que empiezan por {@value #PREFIJO_OCULTO} son sets secretos y no se listan.
     */
    public List<String> sets() {
        if (!Files.isDirectory(carpeta)) return List.of();
        try (Stream<Path> s = Files.list(carpeta)) {
            return s.filter(Files::isDirectory)
                    .filter(d -> !d.getFileName().toString().startsWith(PREFIJO_OCULTO))
                    .filter(d -> !archivos(d).isEmpty())
                    .map(d -> d.getFileName().toString())
                    .sorted()
                    .toList();
        } catch (IOException e) {
            System.err.println("No se pudieron listar los sets de " + carpeta + ": " + e.getMessage());
            return List.of();
        }
    }

    /** Archivos del set: tipo de ficha → .obj. Solo incluye las fichas que el set trae. */
    public Map<TipoPieza, Path> archivos(String set) {
        return archivos(carpeta.resolve(set));
    }

    private static Map<TipoPieza, Path> archivos(Path dir) {
        Map<TipoPieza, Path> archivos = new EnumMap<>(TipoPieza.class);
        try (Stream<Path> s = Files.list(dir)) {
            s.filter(Files::isRegularFile)
                    .sorted()
                    .forEach(f -> tipoDe(f.getFileName().toString()).ifPresent(t -> archivos.putIfAbsent(t, f)));
        } catch (IOException e) {
            System.err.println("No se pudo leer el set " + dir + ": " + e.getMessage());
        }
        return archivos;
    }

    /** Tipo de ficha según el nombre del archivo, o vacío si no es un .obj o no nombra ninguna ficha. */
    static Optional<TipoPieza> tipoDe(String nombreArchivo) {
        String nombre = nombreArchivo.toLowerCase(Locale.ROOT).replace('ó', 'o');
        if (!nombre.endsWith(EXTENSION)) return Optional.empty();
        for (String parte : nombre.substring(0, nombre.length() - EXTENSION.length()).split("[_\\-. ]+")) {
            for (TipoPieza tipo : TipoPieza.values()) {
                if (parte.equals(tipo.name().toLowerCase(Locale.ROOT))) return Optional.of(tipo);
            }
        }
        return Optional.empty();
    }
}
