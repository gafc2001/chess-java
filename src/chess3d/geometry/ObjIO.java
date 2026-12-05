package chess3d.geometry;

import java.awt.Color;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Lectura y escritura de modelos 3D en formato Wavefront OBJ (el que exportan Blender,
 * Tinkercad, etc.).
 *
 * <p>Al leer, el modelo se <b>prepara</b> para usarse como ficha:
 * <ol>
 *   <li>Se simplifica si tiene demasiadas caras (el render es por software).</li>
 *   <li>Se pone de pie: el eje más alto pasa a ser la vertical.</li>
 *   <li>Se centra sobre el origen, apoyado en y=0, con altura 1.</li>
 * </ol>
 *
 * <p><b>Colores.</b> Se leen de dos formas: colores de vértice ({@code v x y z r g b}) y
 * materiales ({@code usemtl} + el {@code .mtl} indicado en {@code mtllib}, color {@code Kd}).
 * Las caras sin color quedan con color {@code null}: el juego las pinta con el color del bando.
 * Al escribir, los colores se guardan como colores de vértice, así el diseño cabe en UN archivo.
 *
 * <p>Lo que se escribe con {@link #write} ya está preparado y se vuelve a leer sin cambios.
 */
public final class ObjIO {

    /** Tamaño máximo del archivo a importar. */
    public static final long MAX_FILE_BYTES = 30L * 1024 * 1024;
    /** Caras máximas tras simplificar (16 peones × este valor deben poder dibujarse con fluidez). */
    public static final int MAX_FACES = 900;

    private static final String MARK = "# chess3d-normalized";

    private ObjIO() { }

    /** Lee y prepara un archivo OBJ (y su .mtl si lo tiene al lado). */
    public static Mesh read(Path file) throws IOException {
        if (Files.size(file) > MAX_FILE_BYTES)
            throw new IOException("El archivo es demasiado grande (máximo " + MAX_FILE_BYTES / (1024 * 1024) + " MB).");
        Path dir = file.toAbsolutePath().getParent();
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return read(r, dir);
        } catch (java.nio.charset.MalformedInputException e) {
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.ISO_8859_1)) {
                return read(r, dir);
            }
        }
    }

    public static Mesh read(String objText) throws IOException { return read(new StringReader(objText), null); }

    public static Mesh read(Reader reader) throws IOException { return read(reader, null); }

    /**
     * @param baseDir carpeta donde buscar el {@code .mtl}; {@code null} = ignorar materiales externos.
     */
    public static Mesh read(Reader reader, Path baseDir) throws IOException {
        List<double[]> verts = new ArrayList<>();          // x, y, z  [, r, g, b]
        List<int[]> faces = new ArrayList<>();
        List<Color> faceColors = new ArrayList<>();
        Map<String, Color> materials = new HashMap<>();
        Color currentMaterial = null;
        boolean normalized = false;

        BufferedReader br = new BufferedReader(reader);
        String line;
        int lineNo = 0;
        while ((line = br.readLine()) != null) {
            lineNo++;
            line = line.trim();
            if (line.startsWith(MARK)) { normalized = true; continue; }
            if (line.startsWith("v ")) {
                String[] t = line.split("\\s+");
                if (t.length < 4) throw new IOException("Vértice mal formado en la línea " + lineNo);
                try {
                    if (t.length >= 7) {
                        verts.add(new double[]{num(t[1]), num(t[2]), num(t[3]), num(t[4]), num(t[5]), num(t[6])});
                    } else {
                        verts.add(new double[]{num(t[1]), num(t[2]), num(t[3])});
                    }
                } catch (NumberFormatException e) {
                    throw new IOException("Número no válido en la línea " + lineNo);
                }
            } else if (line.startsWith("f ")) {
                String[] t = line.split("\\s+");
                int[] idx = new int[t.length - 1];
                for (int i = 1; i < t.length; i++) {
                    String head = t[i].split("/")[0];
                    int v;
                    try { v = Integer.parseInt(head); }
                    catch (NumberFormatException e) { throw new IOException("Cara mal formada en la línea " + lineNo); }
                    idx[i - 1] = v < 0 ? verts.size() + v : v - 1;      // índices negativos = relativos
                    if (idx[i - 1] < 0 || idx[i - 1] >= verts.size())
                        throw new IOException("La cara de la línea " + lineNo + " usa un vértice inexistente");
                }
                if (idx.length >= 3) {
                    faces.add(idx);
                    faceColors.add(currentMaterial != null ? currentMaterial : vertexColor(verts, idx));
                }
            } else if (line.startsWith("mtllib ") && baseDir != null) {
                loadMaterials(baseDir.resolve(line.substring(7).trim()), materials);
            } else if (line.startsWith("usemtl ")) {
                currentMaterial = materials.get(line.substring(7).trim());
            }
        }
        if (faces.isEmpty()) throw new IOException("El archivo no contiene caras 3D.");

        if (faces.size() > MAX_FACES) {
            for (int res = 64; res >= 4 && faces.size() > MAX_FACES; res -= 4) {
                Simplified s = cluster(verts, faces, faceColors, res);
                if (s.faces.size() <= MAX_FACES || res <= 8) {
                    verts = s.verts; faces = s.faces; faceColors = s.colors;
                }
            }
            if (faces.isEmpty()) throw new IOException("El modelo no se pudo simplificar.");
        }

        if (!normalized) normalize(verts);

        List<Face> out = new ArrayList<>(faces.size());
        for (int k = 0; k < faces.size(); k++) {
            int[] f = faces.get(k);
            Vec3[] pts = new Vec3[f.length];
            for (int i = 0; i < f.length; i++) {
                double[] v = verts.get(f[i]);
                pts[i] = new Vec3(v[0], v[1], v[2]);
            }
            out.add(new Face(faceColors.get(k), pts));
        }
        return new Mesh(out, true);
    }

    /**
     * Escribe la malla como OBJ (con la marca de "ya preparado"). Las caras con color se guardan
     * con colores de vértice; las caras con color {@code null} sin color (= color del bando).
     */
    public static String write(Mesh mesh) {
        record Key(Vec3 p, Color c) { }
        Map<Key, Integer> index = new LinkedHashMap<>();
        StringBuilder fs = new StringBuilder();
        for (Face f : mesh.faces()) {
            fs.append('f');
            for (Vec3 p : f.points) {
                Key k = new Key(p, f.color);
                Integer i = index.get(k);
                if (i == null) { i = index.size() + 1; index.put(k, i); }
                fs.append(' ').append(i);
            }
            fs.append('\n');
        }
        StringBuilder sb = new StringBuilder();
        sb.append(MARK).append('\n');
        sb.append("# Diseño de ficha generado por chess3d: ").append(mesh.faces().size()).append(" caras\n");
        for (Key k : index.keySet()) {
            Vec3 p = k.p();
            if (k.c() == null) {
                sb.append(String.format(Locale.ROOT, "v %.5f %.5f %.5f%n", p.x(), p.y(), p.z()));
            } else {
                sb.append(String.format(Locale.ROOT, "v %.5f %.5f %.5f %.4f %.4f %.4f%n", p.x(), p.y(), p.z(),
                        k.c().getRed() / 255.0, k.c().getGreen() / 255.0, k.c().getBlue() / 255.0));
            }
        }
        sb.append(fs);
        return sb.toString();
    }

    // ------------------------------------------------------------------ Colores

    private static double num(String s) { return Double.parseDouble(s); }

    /** Color de una cara a partir de sus vértices: promedio de los que tienen color, o null. */
    private static Color vertexColor(List<double[]> verts, int[] idx) {
        double r = 0, g = 0, b = 0;
        int n = 0;
        for (int i : idx) {
            double[] v = verts.get(i);
            if (v.length >= 6) { r += v[3]; g += v[4]; b += v[5]; n++; }
        }
        if (n == 0) return null;
        return toColor(r / n, g / n, b / n);
    }

    /** Acepta componentes 0..1 (lo estándar) o 0..255. */
    private static Color toColor(double r, double g, double b) {
        double scale = (r > 1 || g > 1 || b > 1) ? 1 : 255;
        return new Color(clamp(r * scale), clamp(g * scale), clamp(b * scale));
    }

    private static int clamp(double v) { return (int) Math.round(Math.max(0, Math.min(255, v))); }

    /** Lee los colores difusos (Kd) de un archivo .mtl. Si no existe, se ignora. */
    private static void loadMaterials(Path mtl, Map<String, Color> out) {
        if (!Files.isRegularFile(mtl)) return;
        try {
            if (Files.size(mtl) > MAX_FILE_BYTES) return;
            String name = null;
            for (String l : Files.readAllLines(mtl, StandardCharsets.ISO_8859_1)) {
                l = l.trim();
                if (l.startsWith("newmtl ")) {
                    name = l.substring(7).trim();
                } else if (l.startsWith("Kd ") && name != null) {
                    String[] t = l.split("\\s+");
                    if (t.length >= 4) out.put(name, toColor(num(t[1]), num(t[2]), num(t[3])));
                }
            }
        } catch (IOException | NumberFormatException e) {
            // Un .mtl dañado no impide usar la forma: las caras quedan sin color
        }
    }

    // ------------------------------------------------------------------ Preparación

    /** Pone el modelo de pie, lo centra, lo apoya en y=0 y lo escala a altura 1. */
    private static void normalize(List<double[]> verts) {
        double[] min = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
        double[] max = {-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (double[] v : verts) for (int k = 0; k < 3; k++) { min[k] = Math.min(min[k], v[k]); max[k] = Math.max(max[k], v[k]); }
        double ex = max[0] - min[0], ey = max[1] - min[1], ez = max[2] - min[2];

        // Muchos programas exportan con Z hacia arriba: el eje claramente más alto pasa a ser Y.
        int up = 1;
        if (ez > ey * 1.2 && ez >= ex) up = 2;
        else if (ex > ey * 1.2 && ex > ez) up = 0;
        for (double[] v : verts) {
            double x = v[0], y = v[1], z = v[2];
            if (up == 2)      { v[0] = x;  v[1] = z; v[2] = -y; }
            else if (up == 0) { v[0] = -y; v[1] = x; v[2] = z; }
        }

        for (int k = 0; k < 3; k++) { min[k] = Double.MAX_VALUE; max[k] = -Double.MAX_VALUE; }
        for (double[] v : verts) for (int k = 0; k < 3; k++) { min[k] = Math.min(min[k], v[k]); max[k] = Math.max(max[k], v[k]); }
        double height = max[1] - min[1];
        if (height <= 0) height = Math.max(max[0] - min[0], max[2] - min[2]);
        double s = height > 0 ? 1.0 / height : 1.0;
        double cx = (min[0] + max[0]) / 2, cz = (min[2] + max[2]) / 2;
        for (double[] v : verts) {
            v[0] = (v[0] - cx) * s;
            v[1] = (v[1] - min[1]) * s;
            v[2] = (v[2] - cz) * s;
        }
    }

    private record Simplified(List<double[]> verts, List<int[]> faces, List<Color> colors) { }

    /**
     * Simplificación por agrupación de vértices: divide el espacio en una rejilla res³,
     * fusiona los vértices de cada celda en su promedio y descarta las caras que se degeneran.
     * Cada cara que sobrevive conserva su color.
     */
    private static Simplified cluster(List<double[]> verts, List<int[]> faces, List<Color> colors, int res) {
        double[] min = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
        double[] max = {-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (double[] v : verts) for (int k = 0; k < 3; k++) { min[k] = Math.min(min[k], v[k]); max[k] = Math.max(max[k], v[k]); }
        double cell = Math.max(max[0] - min[0], Math.max(max[1] - min[1], max[2] - min[2])) / res;
        if (cell <= 0) cell = 1;

        Map<Long, Integer> cellIndex = new HashMap<>();
        List<double[]> sums = new ArrayList<>();
        int[] remap = new int[verts.size()];
        for (int i = 0; i < verts.size(); i++) {
            double[] v = verts.get(i);
            long ix = (long) ((v[0] - min[0]) / cell), iy = (long) ((v[1] - min[1]) / cell), iz = (long) ((v[2] - min[2]) / cell);
            long key = (ix * 4096 + iy) * 4096 + iz;
            Integer ci = cellIndex.get(key);
            if (ci == null) { ci = sums.size(); cellIndex.put(key, ci); sums.add(new double[4]); }
            double[] s = sums.get(ci);
            s[0] += v[0]; s[1] += v[1]; s[2] += v[2]; s[3]++;
            remap[i] = ci;
        }
        List<double[]> newVerts = new ArrayList<>(sums.size());
        for (double[] s : sums) newVerts.add(new double[]{s[0] / s[3], s[1] / s[3], s[2] / s[3]});

        List<int[]> newFaces = new ArrayList<>();
        List<Color> newColors = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int k = 0; k < faces.size(); k++) {
            List<Integer> poly = new ArrayList<>();
            for (int vi : faces.get(k)) {
                int m = remap[vi];
                if (poly.isEmpty() || poly.get(poly.size() - 1) != m) poly.add(m);
            }
            if (poly.size() > 1 && poly.get(0).equals(poly.get(poly.size() - 1))) poly.remove(poly.size() - 1);
            if (new HashSet<>(poly).size() < 3) continue;
            List<Integer> sorted = new ArrayList<>(poly);
            sorted.sort(null);
            if (!seen.add(sorted + "|" + Objects.hashCode(colors.get(k)))) continue;
            newFaces.add(poly.stream().mapToInt(Integer::intValue).toArray());
            newColors.add(colors.get(k));
        }
        return new Simplified(newVerts, newFaces, newColors);
    }
}
