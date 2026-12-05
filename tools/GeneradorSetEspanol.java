import chess3d.geometry.Mesh;
import chess3d.geometry.MeshBuilder;
import chess3d.geometry.ObjIO;

import java.awt.Color;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Genera un set de fichas de ajedrez con temática ESPAÑOLA del siglo XVI (diseño original), PINTADO,
 * en formato .obj con colores de vértice, listo para cargarse en "Personalizar fichas".
 * Es la contraparte del set inca: reutiliza sus piezas comunes (pedestal, esferas, discos...).
 *
 * <ul>
 *   <li>Peón: piquero con morrión de acero, coraza y pica.</li>
 *   <li>Caballo: corcel de guerra con caparazón rojo y gualdo, crin negra y penacho.</li>
 *   <li>Alfil: obispo con mitra, roquete blanco, cruz pectoral y báculo.</li>
 *   <li>Torre: torre de castillo castellano con almenas, puerta en arco y bandera.</li>
 *   <li>Reina: reina con vestido acampanado (verdugado), gorguera y corona.</li>
 *   <li>Rey: rey con armadura, capa roja, gorguera, corona imperial y espada.</li>
 * </ul>
 *
 * El pedestal se deja SIN color: el juego lo pinta con el color del bando (marfil o ébano).
 * El frente de cada figura mira hacia -Z (hacia el rival).
 *
 * <pre>
 *   javac -encoding UTF-8 -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
 *   javac -encoding UTF-8 -cp out -d out tools/GeneradorSetInca.java tools/GeneradorSetEspanol.java
 *   java -cp out GeneradorSetEspanol resources/modelos_ejemplo/español
 * </pre>
 */
public class GeneradorSetEspanol {

    // Paleta inspirada en los colores de Castilla y la armería del siglo XVI
    static final Color ROJO       = new Color(170, 21, 27);
    static final Color GUALDO     = new Color(241, 191, 0);
    static final Color DORADO     = new Color(214, 168, 56);
    static final Color ACERO      = new Color(150, 156, 166);
    static final Color ACERO_C    = new Color(196, 202, 210);
    static final Color GRANATE    = new Color(110, 18, 36);
    static final Color MORADO     = new Color(96, 38, 108);
    static final Color BLANCO     = new Color(240, 236, 226);
    static final Color PIEL       = new Color(222, 178, 140);
    static final Color CASTANO    = new Color(124, 74, 40);
    static final Color MARRON     = new Color(98, 62, 34);
    static final Color MARRON_OSC = new Color(58, 36, 22);
    static final Color NEGRO      = new Color(30, 28, 28);
    static final Color PIEDRA     = new Color(176, 160, 130);
    static final Color PIEDRA_C   = new Color(198, 184, 152);
    static final Color OSCURO     = new Color(40, 32, 28);

    public static void main(String[] args) throws Exception {
        Path dir = Path.of(args.length > 0 ? args[0] : "resources/modelos_ejemplo/español");
        Files.createDirectories(dir);
        guardar(dir, "espanol_peon_piquero.obj", peon());
        guardar(dir, "espanol_caballo_corcel.obj", caballo());
        guardar(dir, "espanol_alfil_obispo.obj", alfil());
        guardar(dir, "espanol_torre_castillo.obj", torre());
        guardar(dir, "espanol_reina_corte.obj", reina());
        guardar(dir, "espanol_rey_armadura.obj", rey());
    }

    // ------------------------------------------------------------------ Fichas

    /** Piquero: jubón rojo, coraza de acero, morrión con cresta y pica. */
    static Mesh peon() {
        MeshBuilder b = GeneradorSetInca.pedestal();
        b.add(MeshBuilder.lathe(new double[][]{
                {0.20, 0.10}, {0.17, 0.30}, {0.15, 0.38}, {0.18, 0.42}, {0.08, 0.46}, {0, 0.46}}, 14, ROJO));
        b.add(MeshBuilder.lathe(new double[][]{{0.18, 0.27}, {0.163, 0.39}, {0, 0.39}}, 14, ACERO));   // coraza
        b.add(GeneradorSetInca.esfera(0.09, 0, 0.55, 0, PIEL));
        b.add(MeshBuilder.lathe(new double[][]{
                {0, 0.585}, {0.15, 0.585}, {0.15, 0.60}, {0, 0.60}}, 16, ACERO));                 // ala del morrión
        b.add(MeshBuilder.lathe(new double[][]{
                {0.095, 0.60}, {0.09, 0.66}, {0.05, 0.70}, {0, 0.71}}, 14, ACERO));               // copa
        b.add(MeshBuilder.box(-0.012, 0.64, -0.08, 0.012, 0.75, 0.08, ACERO_C, true));   // cresta
        b.add(MeshBuilder.box(0.20, 0.10, -0.02, 0.23, 0.95, 0.01, MARRON, true));       // pica
        b.add(GeneradorSetInca.mover(
                MeshBuilder.lathe(new double[][]{{0.03, 0}, {0, 0.12}}, 4, ACERO_C), 0.215, 0.95, -0.005));
        return b.build();
    }

    /** Corcel de guerra con caparazón en los colores de Castilla, girado para verse de perfil. */
    static Mesh caballo() {
        MeshBuilder b = GeneradorSetInca.pedestal();
        b.add(GeneradorSetInca.elipsoide(0.14, 0.13, 0.25, 0, 0.42, 0.05, CASTANO));     // cuerpo
        for (double x : new double[]{-0.09, 0.05})
            for (double z : new double[]{-0.10, 0.19})
                b.add(MeshBuilder.box(x, 0.10, z, x + 0.05, 0.34, z + 0.05, CASTANO, true)); // patas
        b.add(MeshBuilder.box(-0.06, 0.45, -0.22, 0.06, 0.72, -0.10, CASTANO, true));    // cuello
        b.add(MeshBuilder.box(-0.055, 0.60, -0.36, 0.055, 0.72, -0.16, CASTANO, true));  // cabeza
        b.add(MeshBuilder.box(-0.045, 0.60, -0.365, 0.045, 0.63, -0.355, NEGRO, true));  // hocico
        b.add(MeshBuilder.box(-0.05, 0.72, -0.19, -0.02, 0.78, -0.16, CASTANO, true));   // orejas
        b.add(MeshBuilder.box(0.02, 0.72, -0.19, 0.05, 0.78, -0.16, CASTANO, true));
        b.add(MeshBuilder.box(-0.02, 0.50, -0.12, 0.02, 0.76, -0.08, NEGRO, true));      // crin
        b.add(MeshBuilder.box(-0.015, 0.74, -0.24, 0.015, 0.84, -0.21, GUALDO, true));   // penacho
        b.add(MeshBuilder.box(-0.16, 0.33, -0.15, 0.16, 0.53, 0.25, ROJO, true));        // caparazón
        b.add(MeshBuilder.box(-0.165, 0.30, -0.155, 0.165, 0.34, 0.255, GUALDO, true));  // ribete
        b.add(MeshBuilder.box(-0.10, 0.53, -0.02, 0.10, 0.57, 0.12, MARRON_OSC, true));  // montura
        b.add(MeshBuilder.box(-0.03, 0.30, 0.29, 0.03, 0.50, 0.34, NEGRO, true));        // cola
        // Girado para que se vea de perfil desde el jugador, con la cabeza hacia el rival
        return b.build().transformed(p -> p.rotateY(Math.PI / 2 - 0.5), null);
    }

    /** Obispo con mitra, roquete, cruz pectoral y báculo. */
    static Mesh alfil() {
        MeshBuilder b = GeneradorSetInca.pedestal();
        b.add(MeshBuilder.lathe(new double[][]{
                {0.24, 0.10}, {0.18, 0.30}, {0.14, 0.55}, {0.17, 0.60}, {0.08, 0.63}, {0, 0.63}}, 14, MORADO));
        b.add(MeshBuilder.lathe(new double[][]{{0.20, 0.38}, {0.16, 0.58}, {0, 0.58}}, 14, BLANCO));   // roquete
        b.add(GeneradorSetInca.esfera(0.085, 0, 0.71, 0, PIEL));
        double[][] mitra = {
                {-0.09, 0.76}, {0.09, 0.76}, {0.10, 0.86}, {0.05, 0.95}, {0, 0.99}, {-0.05, 0.95}, {-0.10, 0.86}};
        b.add(MeshBuilder.extrude(mitra, 0.14, BLANCO));
        b.add(MeshBuilder.box(-0.095, 0.76, -0.075, 0.095, 0.79, 0.075, DORADO, true));  // banda de la mitra
        b.add(MeshBuilder.box(-0.012, 0.79, -0.078, 0.012, 0.95, -0.068, DORADO, true)); // franja frontal
        b.add(MeshBuilder.box(-0.012, 0.40, -0.205, 0.012, 0.50, -0.185, DORADO, true)); // cruz pectoral
        b.add(MeshBuilder.box(-0.04, 0.46, -0.205, 0.04, 0.48, -0.185, DORADO, true));
        b.add(MeshBuilder.box(0.21, 0.10, -0.015, 0.24, 0.92, 0.015, DORADO, true));     // báculo
        b.add(MeshBuilder.box(0.21, 0.92, -0.015, 0.30, 0.95, 0.015, DORADO, true));
        b.add(MeshBuilder.box(0.27, 0.86, -0.015, 0.30, 0.92, 0.015, DORADO, true));
        return b.build();
    }

    /** Torre redonda de castillo castellano con almenas, puerta en arco, ventana y bandera. */
    static Mesh torre() {
        MeshBuilder b = GeneradorSetInca.pedestal();
        b.add(MeshBuilder.box(-0.27, 0.10, -0.27, 0.27, 0.18, 0.27, PIEDRA, false));
        b.add(MeshBuilder.lathe(new double[][]{{0.22, 0.18}, {0.20, 0.68}, {0, 0.68}}, 16, PIEDRA_C));   // cuerpo
        b.add(MeshBuilder.lathe(new double[][]{{0.20, 0.66}, {0.24, 0.66}, {0.24, 0.74}, {0, 0.74}}, 16, PIEDRA)); // adarve
        for (int i = 0; i < 8; i++) {                                                     // almenas
            double a = 2 * Math.PI * i / 8, x = 0.20 * Math.cos(a), z = 0.20 * Math.sin(a), m = 0.035;
            b.add(MeshBuilder.box(x - m, 0.74, z - m, x + m, 0.82, z + m, PIEDRA, false));
        }
        double[][] puerta = {
                {-0.06, 0.18}, {0.06, 0.18}, {0.06, 0.32}, {0.04, 0.36}, {0, 0.375}, {-0.04, 0.36}, {-0.06, 0.32}};
        b.add(GeneradorSetInca.mover(MeshBuilder.extrude(puerta, 0.03, OSCURO), 0, 0, -0.21));
        b.add(MeshBuilder.box(-0.02, 0.48, -0.215, 0.02, 0.56, -0.195, OSCURO, true));   // ventana
        b.add(MeshBuilder.box(-0.01, 0.74, -0.01, 0.01, 1.00, 0.01, MARRON, true));      // mástil
        b.add(MeshBuilder.box(0.01, 0.90, -0.005, 0.14, 0.92, 0.005, ROJO, true));       // bandera
        b.add(MeshBuilder.box(0.01, 0.92, -0.005, 0.14, 0.96, 0.005, GUALDO, true));
        b.add(MeshBuilder.box(0.01, 0.96, -0.005, 0.14, 0.98, 0.005, ROJO, true));
        return b.build();
    }

    /** Reina con verdugado granate, ribete de oro, gorguera blanca y corona. */
    static Mesh reina() {
        MeshBuilder b = GeneradorSetInca.pedestal();
        b.add(MeshBuilder.lathe(new double[][]{
                {0.27, 0.10}, {0.25, 0.20}, {0.20, 0.35}, {0.12, 0.52}, {0.11, 0.60}, {0.13, 0.63},
                {0.06, 0.66}, {0, 0.66}}, 16, GRANATE));
        b.add(MeshBuilder.lathe(new double[][]{{0.265, 0.14}, {0.258, 0.18}, {0, 0.18}}, 16, DORADO)); // ribete
        b.add(MeshBuilder.box(-0.04, 0.22, -0.235, 0.04, 0.45, -0.17, DORADO, true));    // peto bordado
        b.add(MeshBuilder.lathe(new double[][]{
                {0, 0.64}, {0.13, 0.64}, {0.13, 0.68}, {0, 0.68}}, 16, BLANCO));                  // gorguera
        b.add(GeneradorSetInca.esfera(0.085, 0, 0.75, 0, PIEL));
        b.add(MeshBuilder.lathe(new double[][]{
                {0.09, 0.74}, {0.09, 0.79}, {0.06, 0.83}, {0, 0.84}}, 14, MARRON_OSC));           // cabello
        b.add(corona(0.085, 0.82, 0.05));
        for (int i = 0; i < 6; i++) {                                                     // puntas de la corona
            double a = 2 * Math.PI * i / 6, x = 0.072 * Math.cos(a), z = 0.072 * Math.sin(a), m = 0.012;
            b.add(MeshBuilder.box(x - m, 0.87, z - m, x + m, 0.91, z + m, DORADO, true));
        }
        b.add(MeshBuilder.box(-0.015, 0.835, -0.095, 0.015, 0.855, -0.08, ROJO, true));  // rubí
        return b.build();
    }

    /** Rey con armadura, faja de oro, capa roja, gorguera, barba, corona imperial y espada. */
    static Mesh rey() {
        MeshBuilder b = GeneradorSetInca.pedestal();
        b.add(MeshBuilder.lathe(new double[][]{
                {0.26, 0.10}, {0.22, 0.30}, {0.17, 0.58}, {0.21, 0.64}, {0.09, 0.68}, {0, 0.68}}, 16, ACERO));
        b.add(MeshBuilder.lathe(new double[][]{{0.215, 0.35}, {0.21, 0.40}, {0, 0.40}}, 16, DORADO));  // faja
        double[][] capa = {{-0.24, 0.12}, {0.24, 0.12}, {0.19, 0.64}, {-0.19, 0.64}};
        b.add(GeneradorSetInca.mover(MeshBuilder.extrude(capa, 0.04, ROJO), 0, 0, 0.22));
        b.add(MeshBuilder.lathe(new double[][]{
                {0, 0.66}, {0.12, 0.66}, {0.12, 0.69}, {0, 0.69}}, 16, BLANCO));                  // gorguera
        b.add(GeneradorSetInca.esfera(0.095, 0, 0.78, 0, PIEL));
        b.add(MeshBuilder.box(-0.05, 0.69, -0.10, 0.05, 0.75, -0.05, MARRON_OSC, true)); // barba
        b.add(MeshBuilder.lathe(new double[][]{{0.095, 0.85}, {0.06, 0.92}, {0, 0.93}}, 14, ROJO));    // bonete
        b.add(corona(0.10, 0.83, 0.06));
        b.add(MeshBuilder.box(-0.012, 0.89, -0.08, 0.012, 0.96, 0.08, DORADO, true));    // arcos
        b.add(MeshBuilder.box(-0.08, 0.89, -0.012, 0.08, 0.96, 0.012, DORADO, true));
        b.add(GeneradorSetInca.esfera(0.03, 0, 0.98, 0, DORADO));                        // orbe
        b.add(MeshBuilder.box(-0.008, 0.99, -0.008, 0.008, 1.10, 0.008, DORADO, true));  // cruz
        b.add(MeshBuilder.box(-0.035, 1.05, -0.008, 0.035, 1.07, 0.008, DORADO, true));
        b.add(MeshBuilder.box(0.22, 0.20, -0.015, 0.245, 0.62, 0.01, ACERO_C, true));    // hoja de la espada
        b.add(MeshBuilder.box(0.18, 0.62, -0.02, 0.285, 0.645, 0.015, DORADO, true));    // guarda
        b.add(MeshBuilder.box(0.222, 0.645, -0.012, 0.243, 0.72, 0.007, MARRON, true));  // empuñadura
        b.add(GeneradorSetInca.esfera(0.022, 0.2325, 0.735, -0.0025, DORADO));           // pomo
        return b.build();
    }

    // ------------------------------------------------------------------ Piezas comunes

    /** Aro de oro hueco (para coronas) de radio exterior r, desde la altura y con alto h. */
    private static Mesh corona(double r, double y, double h) {
        double ri = r - 0.015;
        return MeshBuilder.lathe(new double[][]{{ri, y}, {r, y}, {r, y + h}, {ri, y + h}, {ri, y}}, 16, DORADO);
    }

    private static void guardar(Path dir, String nombre, Mesh m) throws Exception {
        String obj = ObjIO.write(m).replace("# chess3d-normalized",
                "# Set ESPAÑOL pintado para ajedrez 3D (diseño original). Cárgalo en 'Personalizar fichas'.");
        Files.writeString(dir.resolve(nombre), obj);
        System.out.println(nombre + ": " + m.faces().size() + " caras");
    }
}
