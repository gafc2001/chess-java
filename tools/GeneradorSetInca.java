import chess3d.geometry.Mesh;
import chess3d.geometry.MeshBuilder;
import chess3d.geometry.ObjIO;
import chess3d.geometry.Vec3;

import java.awt.Color;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.UnaryOperator;

/**
 * Genera un set de fichas de ajedrez con temática INCA (diseño original), PINTADO, en formato
 * .obj con colores de vértice, listo para cargarse en "Personalizar fichas".
 *
 * <ul>
 *   <li>Peón: guerrero inca (awqa) con casco dorado, escudo y lanza.</li>
 *   <li>Caballo: llama con manta roja y flecos verdes.</li>
 *   <li>Alfil: sacerdote (willaq umu) con corona de oro en forma de tumi.</li>
 *   <li>Torre: templo de piedra escalonado con hornacina trapezoidal.</li>
 *   <li>Reina: Coya con ñañaca (tocado) azul y disco solar de oro.</li>
 *   <li>Rey: Sapa Inca con mascaypacha, plumas, sol Inti de oro en el pecho y cetro.</li>
 * </ul>
 *
 * El pedestal se deja SIN color: el juego lo pinta con el color del bando (marfil o ébano),
 * y en el bando negro oscurece los demás colores para que ambos bandos se distingan.
 * El frente de cada figura mira hacia -Z (hacia el rival).
 *
 * <pre>
 *   javac -encoding UTF-8 -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
 *   javac -encoding UTF-8 -cp out -d out tools/GeneradorSetInca.java
 *   java -cp out GeneradorSetInca resources/modelos_ejemplo/inca
 * </pre>
 */
public class GeneradorSetInca {

    // Paleta inspirada en los ajedreces artesanales andinos
    static final Color ROJO     = new Color(178, 34, 34);
    static final Color GRANATE  = new Color(120, 18, 24);
    static final Color DORADO   = new Color(214, 168, 56);
    static final Color VERDE    = new Color(34, 122, 74);
    static final Color AZUL     = new Color(38, 74, 152);
    static final Color NARANJA  = new Color(216, 110, 40);
    static final Color PIEL     = new Color(178, 114, 74);
    static final Color CREMA    = new Color(232, 218, 190);
    static final Color MARRON   = new Color(108, 70, 40);
    static final Color PIEDRA   = new Color(150, 140, 124);
    static final Color PIEDRA_C = new Color(174, 164, 146);
    static final Color OSCURO   = new Color(40, 32, 28);
    static final Color BLANCO   = new Color(240, 236, 226);
    /** Sin color propio: el juego usa el color del bando. */
    static final Color BANDO    = null;

    public static void main(String[] args) throws Exception {
        Path dir = Path.of(args.length > 0 ? args[0] : "resources/modelos_ejemplo/inca");
        Files.createDirectories(dir);
        guardar(dir, "inca_peon_guerrero.obj", peon());
        guardar(dir, "inca_caballo_llama.obj", caballo());
        guardar(dir, "inca_alfil_sacerdote.obj", alfil());
        guardar(dir, "inca_torre_templo.obj", torre());
        guardar(dir, "inca_reina_coya.obj", reina());
        guardar(dir, "inca_rey_sapa_inca.obj", rey());
    }

    // ------------------------------------------------------------------ Fichas

    /** Guerrero inca: túnica (unku), casco con cresta, escudo redondo al frente y lanza. */
    static Mesh peon() {
        MeshBuilder b = pedestal();
        b.add(MeshBuilder.lathe(new double[][]{
                {0.21, 0.10}, {0.18, 0.30}, {0.16, 0.38}, {0.19, 0.42}, {0.08, 0.46}, {0, 0.46}}, 14, ROJO));
        b.add(esfera(0.09, 0, 0.55, 0, PIEL));
        b.add(MeshBuilder.lathe(new double[][]{
                {0.105, 0.55}, {0.105, 0.60}, {0.07, 0.66}, {0, 0.675}}, 14, DORADO));      // casco
        b.add(MeshBuilder.box(-0.015, 0.62, -0.09, 0.015, 0.73, 0.08, VERDE, true));     // cresta
        b.add(disco(0.14, 0.035, 0, 0.32, -0.20, DORADO));                               // escudo
        b.add(MeshBuilder.box(-0.03, 0.29, -0.245, 0.03, 0.35, -0.225, AZUL, true));     // emblema
        b.add(MeshBuilder.box(0.20, 0.10, -0.02, 0.235, 0.80, 0.015, MARRON, true));     // lanza
        b.add(mover(MeshBuilder.lathe(new double[][]{{0.035, 0}, {0, 0.10}}, 4, DORADO), 0.2175, 0.80, 0));
        return b.build();
    }

    /** Llama con manta (el caballo inca), girada para verse de perfil. */
    static Mesh caballo() {
        MeshBuilder b = pedestal();
        b.add(elipsoide(0.15, 0.12, 0.25, 0, 0.40, 0.05, CREMA));                       // cuerpo
        for (double x : new double[]{-0.09, 0.07})
            for (double z : new double[]{-0.10, 0.19})
                b.add(MeshBuilder.box(x, 0.10, z, x + 0.05, 0.34, z + 0.05, CREMA, true)); // patas
        b.add(MeshBuilder.box(-0.055, 0.42, -0.24, 0.055, 0.74, -0.13, CREMA, true));    // cuello
        b.add(MeshBuilder.box(-0.065, 0.68, -0.33, 0.065, 0.79, -0.12, CREMA, true));    // cabeza
        b.add(MeshBuilder.box(-0.04, 0.70, -0.335, 0.04, 0.73, -0.325, OSCURO, true));   // hocico
        b.add(MeshBuilder.box(-0.06, 0.79, -0.17, -0.025, 0.88, -0.14, MARRON, true));   // orejas
        b.add(MeshBuilder.box(0.025, 0.79, -0.17, 0.06, 0.88, -0.14, MARRON, true));
        b.add(MeshBuilder.box(-0.17, 0.47, -0.08, 0.17, 0.50, 0.17, ROJO, true));        // manta
        b.add(MeshBuilder.box(-0.175, 0.38, -0.08, -0.15, 0.48, 0.17, VERDE, true));     // flecos
        b.add(MeshBuilder.box(0.15, 0.38, -0.08, 0.175, 0.48, 0.17, VERDE, true));
        b.add(MeshBuilder.box(-0.10, 0.50, -0.02, 0.10, 0.515, 0.11, DORADO, true));     // adorno
        b.add(MeshBuilder.box(-0.03, 0.40, 0.28, 0.03, 0.50, 0.34, CREMA, true));        // cola
        // Girada para que se vea de perfil desde el jugador, con la cabeza hacia el rival
        return b.build().transformed(p -> p.rotateY(Math.PI / 2 - 0.5), null);
    }

    /** Sacerdote con corona en forma de tumi (cuchillo ceremonial). */
    static Mesh alfil() {
        MeshBuilder b = pedestal();
        b.add(MeshBuilder.lathe(new double[][]{
                {0.24, 0.10}, {0.18, 0.30}, {0.14, 0.55}, {0.17, 0.60}, {0.08, 0.63}, {0, 0.63}}, 14, VERDE));
        b.add(esfera(0.09, 0, 0.72, 0, PIEL));
        double[][] tumi = {
                {-0.13, 0.82}, {-0.11, 0.785}, {-0.06, 0.765}, {0, 0.76}, {0.06, 0.765}, {0.11, 0.785},
                {0.13, 0.82}, {0.03, 0.84}, {0.03, 0.93}, {0.075, 0.97}, {0, 1.03}, {-0.075, 0.97},
                {-0.03, 0.93}, {-0.03, 0.84}};
        b.add(MeshBuilder.extrude(tumi, 0.05, DORADO));
        b.add(MeshBuilder.box(-0.10, 0.36, -0.17, 0.10, 0.40, -0.13, ROJO, true));       // faja
        b.add(MeshBuilder.box(-0.04, 0.20, -0.215, 0.04, 0.34, -0.19, DORADO, true));    // pectoral
        return b.build();
    }

    /** Templo de piedra escalonado (ushnu) con hornacina trapezoidal y almenas. */
    static Mesh torre() {
        MeshBuilder b = pedestal();
        b.add(MeshBuilder.box(-0.29, 0.10, -0.29, 0.29, 0.19, 0.29, PIEDRA, false));
        b.add(MeshBuilder.box(-0.24, 0.19, -0.24, 0.24, 0.28, 0.24, PIEDRA_C, false));
        Mesh cuerpo = MeshBuilder.lathe(new double[][]{{0.29, 0.28}, {0.23, 0.70}, {0, 0.70}}, 4, PIEDRA);
        b.add(cuerpo.transformed(p -> p.rotateY(Math.PI / 4), null));                    // tronco de pirámide
        double[][] hornacina = {{-0.08, 0.33}, {0.08, 0.33}, {0.055, 0.56}, {-0.055, 0.56}};
        b.add(mover(MeshBuilder.extrude(hornacina, 0.03, OSCURO), 0, 0, -0.19));
        b.add(MeshBuilder.box(-0.17, 0.62, -0.18, 0.17, 0.65, -0.165, DORADO, true));    // friso de oro
        double s = 0.16, m = 0.045;
        for (double[] p : new double[][]{{s, s}, {-s, s}, {s, -s}, {-s, -s}})
            b.add(MeshBuilder.box(p[0] - m, 0.70, p[1] - m, p[0] + m, 0.79, p[1] + m, PIEDRA_C, false));
        return b.build();
    }

    /** Coya (reina inca) con vestido acampanado, ñañaca y disco solar en la frente. */
    static Mesh reina() {
        MeshBuilder b = pedestal();
        b.add(MeshBuilder.lathe(new double[][]{
                {0.26, 0.10}, {0.21, 0.25}, {0.14, 0.50}, {0.12, 0.62}, {0.16, 0.66}, {0.07, 0.69}, {0, 0.69}}, 16, NARANJA));
        b.add(MeshBuilder.lathe(new double[][]{{0.235, 0.17}, {0.225, 0.21}, {0, 0.21}}, 16, ROJO));   // franja
        b.add(esfera(0.095, 0, 0.785, 0, PIEL));
        b.add(MeshBuilder.lathe(new double[][]{
                {0.115, 0.74}, {0.115, 0.81}, {0.08, 0.88}, {0, 0.90}}, 14, AZUL));          // ñañaca
        b.add(MeshBuilder.box(-0.11, 0.60, 0.04, 0.11, 0.83, 0.11, AZUL, true));         // tela por detrás
        b.add(disco(0.06, 0.02, 0, 0.86, -0.10, DORADO));                                // disco solar
        b.add(MeshBuilder.box(-0.012, 0.88, -0.012, 0.012, 0.98, 0.012, ROJO, true));    // pluma
        return b.build();
    }

    /** Sapa Inca con mascaypacha (borla), tres plumas, sol Inti en el pecho y cetro. */
    static Mesh rey() {
        MeshBuilder b = pedestal();
        b.add(MeshBuilder.lathe(new double[][]{
                {0.26, 0.10}, {0.21, 0.30}, {0.16, 0.58}, {0.21, 0.64}, {0.09, 0.68}, {0, 0.68}}, 16, ROJO));
        b.add(MeshBuilder.lathe(new double[][]{{0.245, 0.15}, {0.235, 0.20}, {0, 0.20}}, 16, DORADO)); // franja
        b.add(esfera(0.10, 0, 0.78, 0, PIEL));
        b.add(MeshBuilder.lathe(new double[][]{{0.11, 0.81}, {0.11, 0.86}, {0, 0.86}}, 14, DORADO));   // llauto
        b.add(MeshBuilder.box(-0.07, 0.73, -0.12, 0.07, 0.81, -0.10, GRANATE, true));    // borla en la frente
        b.add(MeshBuilder.box(-0.065, 0.86, -0.015, -0.035, 1.04, 0.015, VERDE, true));  // plumas
        b.add(MeshBuilder.box(-0.015, 0.86, -0.015, 0.015, 1.13, 0.015, BLANCO, true));
        b.add(MeshBuilder.box(0.035, 0.86, -0.015, 0.065, 1.04, 0.015, VERDE, true));
        b.add(mover(MeshBuilder.extrude(estrella(16, 0.11, 0.075), 0.03, DORADO), 0, 0.45, -0.185));  // Inti
        b.add(MeshBuilder.box(0.22, 0.10, -0.02, 0.25, 0.86, 0.01, MARRON, true));       // cetro
        b.add(mover(MeshBuilder.extrude(estrella(8, 0.06, 0.03), 0.04, DORADO), 0.235, 0.89, -0.005));
        return b.build();
    }

    // ------------------------------------------------------------------ Piezas comunes

    /** Pedestal común, sin color propio: toma el color del bando (marfil o ébano). */
    private static MeshBuilder pedestal() {
        return new MeshBuilder().add(MeshBuilder.lathe(new double[][]{
                {0, 0}, {0.36, 0}, {0.36, 0.05}, {0.33, 0.08}, {0.30, 0.10}, {0, 0.10}}, 16, BANDO));
    }

    private static Mesh esfera(double r, double cx, double cy, double cz, Color c) {
        return elipsoide(r, r, r, cx, cy, cz, c);
    }

    private static Mesh elipsoide(double rx, double ry, double rz, double cx, double cy, double cz, Color c) {
        int n = 8;
        double[][] perfil = new double[n + 1][];
        for (int i = 0; i <= n; i++) {
            double a = -Math.PI / 2 + Math.PI * i / n;
            perfil[i] = new double[]{(i == 0 || i == n) ? 0 : Math.cos(a), Math.sin(a)};
        }
        Mesh unidad = MeshBuilder.lathe(perfil, 12, c);
        return unidad.transformed(p -> new Vec3(p.x() * rx + cx, p.y() * ry + cy, p.z() * rz + cz), null);
    }

    /** Disco de radio r y grosor t, de cara al frente (-Z), centrado en (cx, cy, cz). */
    private static Mesh disco(double r, double t, double cx, double cy, double cz, Color c) {
        Mesh d = MeshBuilder.lathe(new double[][]{{0, 0}, {r, 0}, {r, t}, {0, t}}, 14, c);
        // rotación: el eje del disco (Y) pasa a apuntar a -Z
        return d.transformed(p -> new Vec3(p.x() + cx, p.z() + cy, -p.y() + cz + t / 2), null);
    }

    /** Silueta de estrella/sol con {@code puntas} picos (sentido antihorario). */
    private static double[][] estrella(int puntas, double rExt, double rInt) {
        double[][] pts = new double[puntas * 2][];
        for (int i = 0; i < puntas * 2; i++) {
            double a = Math.PI / 2 + Math.PI * i / puntas;
            double r = i % 2 == 0 ? rExt : rInt;
            pts[i] = new double[]{r * Math.cos(a), r * Math.sin(a)};
        }
        return pts;
    }

    private static Mesh mover(Mesh m, double dx, double dy, double dz) {
        UnaryOperator<Vec3> t = p -> new Vec3(p.x() + dx, p.y() + dy, p.z() + dz);
        return m.transformed(t, null);
    }

    private static void guardar(Path dir, String nombre, Mesh m) throws Exception {
        String obj = ObjIO.write(m).replace("# chess3d-normalized",
                "# Set INCA pintado para ajedrez 3D (diseño original). Cárgalo en 'Personalizar fichas'.");
        Files.writeString(dir.resolve(nombre), obj);
        System.out.println(nombre + ": " + m.faces().size() + " caras");
    }
}
