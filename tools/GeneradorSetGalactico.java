import chess3d.geometry.Mesh;
import chess3d.geometry.MeshBuilder;
import chess3d.geometry.ObjIO;
import chess3d.geometry.Vec3;

import java.awt.Color;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.UnaryOperator;

/**
 * Genera el set SECRETO "Galáctico" (diseño original y simple, de soldados espaciales con
 * armadura) en formato .obj con colores de vértice. Se desbloquea con el código Konami en
 * "Personalizar fichas".
 *
 * <ul>
 *   <li>Peón: soldado con armadura pesada, hombreras redondas, visor naranja y rifle.</li>
 *   <li>Caballo: robot caminante de dos patas con cabina y dos cañones.</li>
 *   <li>Alfil: francotirador con traje oscuro, gafas verdes y rifle largo.</li>
 *   <li>Torre: tanque con orugas, torreta, cañón y antena.</li>
 *   <li>Reina: comandante con armadura clara, coraza acampanada y auricular.</li>
 *   <li>Rey: comandante pesado a cara descubierta, hombreras doradas, cañón y estandarte.</li>
 * </ul>
 *
 * Igual que el set inca: el pedestal va SIN color (toma el del bando) y el frente mira a -Z.
 * Se guarda en una carpeta que empieza por "_", que el catálogo de sets no lista.
 *
 * <pre>
 *   javac -encoding UTF-8 -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
 *   javac -encoding UTF-8 -cp out -d out tools/GeneradorSetGalactico.java
 *   java -cp out GeneradorSetGalactico resources/modelos_ejemplo/_galactico
 * </pre>
 */
public class GeneradorSetGalactico {

    static final Color AZUL       = new Color(44, 78, 160);
    static final Color AZUL_CLARO = new Color(78, 120, 200);
    static final Color METAL      = new Color(118, 124, 134);
    static final Color METAL_OSC  = new Color(58, 62, 70);
    static final Color TRAJE      = new Color(34, 37, 44);
    static final Color VISOR      = new Color(242, 150, 48);
    static final Color VERDE      = new Color(90, 225, 120);
    static final Color DORADO     = new Color(220, 176, 64);
    static final Color PIEL       = new Color(196, 144, 106);
    static final Color PELO       = new Color(52, 36, 28);
    static final Color ROJO       = new Color(186, 46, 46);
    /** Sin color propio: el juego usa el color del bando. */
    static final Color BANDO      = null;

    public static void main(String[] args) throws Exception {
        Path dir = Path.of(args.length > 0 ? args[0] : "resources/modelos_ejemplo/_galactico");
        Files.createDirectories(dir);
        guardar(dir, "galactico_peon_soldado.obj", peon());
        guardar(dir, "galactico_caballo_caminante.obj", caballo());
        guardar(dir, "galactico_alfil_francotirador.obj", alfil());
        guardar(dir, "galactico_torre_tanque.obj", torre());
        guardar(dir, "galactico_reina_comandante.obj", reina());
        guardar(dir, "galactico_rey_general.obj", rey());
    }

    // ------------------------------------------------------------------ Fichas

    /** Soldado con armadura pesada: hombreras esféricas, casco con visor y rifle al frente. */
    static Mesh peon() {
        MeshBuilder b = pedestal();
        piernas(b, 0.045, 0.125, 0.30, METAL_OSC);
        caja(b, -0.16, 0.28, -0.11, 0.16, 0.52, 0.11, AZUL);            // torso
        caja(b, -0.10, 0.31, -0.125, 0.10, 0.43, -0.11, METAL);        // placa del vientre
        caja(b, -0.11, 0.36, 0.11, 0.11, 0.54, 0.18, METAL_OSC);       // mochila
        b.add(esfera(0.095, -0.19, 0.47, 0, AZUL_CLARO));              // hombreras
        b.add(esfera(0.095, 0.19, 0.47, 0, AZUL_CLARO));
        b.add(esfera(0.12, 0, 0.64, 0.01, AZUL));                      // casco
        caja(b, -0.075, 0.61, -0.122, 0.075, 0.68, -0.09, VISOR);      // visor
        caja(b, 0.06, 0.35, -0.30, 0.14, 0.43, 0.02, METAL);           // rifle
        caja(b, 0.085, 0.37, -0.38, 0.115, 0.41, -0.30, METAL_OSC);    // cañón del rifle
        return b.build();
    }

    /** Robot caminante: dos patas, cuerpo con cabina naranja y dos cañones laterales. */
    static Mesh caballo() {
        MeshBuilder b = pedestal();
        for (double s : new double[]{-1, 1}) {
            caja(b, s * 0.08 - 0.04, 0.10, -0.12, s * 0.08 + 0.04, 0.14, 0.10, METAL_OSC);  // pies
            caja(b, s * 0.08 - 0.035, 0.14, -0.03, s * 0.08 + 0.035, 0.36, 0.03, METAL);   // patas
            caja(b, s * 0.235 - 0.03, 0.44, -0.36, s * 0.235 + 0.03, 0.50, 0.04, METAL);   // cañones
            caja(b, s * 0.235 - 0.04, 0.42, -0.06, s * 0.235 + 0.04, 0.52, 0.06, METAL_OSC);
        }
        caja(b, -0.18, 0.34, -0.06, 0.18, 0.40, 0.06, METAL_OSC);      // cadera
        caja(b, -0.20, 0.40, -0.16, 0.20, 0.62, 0.14, AZUL);           // cuerpo
        caja(b, -0.12, 0.48, -0.175, 0.12, 0.56, -0.16, VISOR);        // cabina
        caja(b, -0.14, 0.62, -0.10, 0.14, 0.66, 0.10, AZUL_CLARO);     // techo
        caja(b, 0.10, 0.66, 0.04, 0.12, 0.82, 0.06, METAL);            // antena
        return b.build();
    }

    /** Francotirador sigiloso: traje oscuro y delgado, gafas verdes y un rifle largo vertical. */
    static Mesh alfil() {
        MeshBuilder b = pedestal();
        piernas(b, 0.03, 0.09, 0.38, TRAJE);
        caja(b, -0.11, 0.36, -0.08, 0.11, 0.62, 0.08, TRAJE);          // torso
        caja(b, -0.08, 0.44, -0.095, 0.08, 0.58, -0.08, METAL_OSC);    // chaleco
        caja(b, -0.09, 0.42, 0.08, 0.09, 0.58, 0.13, METAL_OSC);       // mochila
        b.add(esfera(0.065, -0.13, 0.60, 0, METAL_OSC));               // hombros
        b.add(esfera(0.065, 0.13, 0.60, 0, METAL_OSC));
        b.add(esfera(0.085, 0, 0.71, 0, TRAJE));                       // cabeza con capucha
        caja(b, -0.065, 0.70, -0.09, -0.01, 0.74, -0.07, VERDE);       // gafas
        caja(b, 0.01, 0.70, -0.09, 0.065, 0.74, -0.07, VERDE);
        caja(b, 0.15, 0.20, -0.02, 0.18, 0.98, 0.02, METAL);           // rifle largo
        caja(b, 0.14, 0.70, -0.06, 0.19, 0.76, -0.02, METAL_OSC);      // mira
        return b.build();
    }

    /** Tanque: orugas, casco, torreta cilíndrica, cañón al frente y antena. */
    static Mesh torre() {
        MeshBuilder b = pedestal();
        caja(b, -0.30, 0.10, -0.26, -0.18, 0.22, 0.26, METAL_OSC);     // orugas
        caja(b, 0.18, 0.10, -0.26, 0.30, 0.22, 0.26, METAL_OSC);
        caja(b, -0.22, 0.16, -0.24, 0.22, 0.32, 0.24, AZUL);           // casco
        caja(b, -0.16, 0.32, -0.04, 0.16, 0.34, 0.20, METAL);          // placa trasera
        b.add(MeshBuilder.lathe(new double[][]{
                {0.15, 0.32}, {0.15, 0.44}, {0.11, 0.48}, {0, 0.48}}, 12, AZUL_CLARO, true));  // torreta
        caja(b, -0.035, 0.37, -0.42, 0.035, 0.43, -0.10, METAL);       // cañón
        caja(b, -0.05, 0.36, -0.46, 0.05, 0.44, -0.40, METAL_OSC);     // boca del cañón
        caja(b, 0.08, 0.48, 0.04, 0.10, 0.74, 0.06, METAL);            // antena
        caja(b, -0.04, 0.48, -0.04, 0.04, 0.51, 0.04, VISOR);          // escotilla
        return b.build();
    }

    /** Comandante: armadura clara, coraza acampanada, cabeza descubierta y auricular. */
    static Mesh reina() {
        MeshBuilder b = pedestal();
        b.add(MeshBuilder.lathe(new double[][]{
                {0.22, 0.10}, {0.17, 0.26}, {0.12, 0.42}, {0, 0.42}}, 12, AZUL));           // falda blindada
        caja(b, -0.12, 0.40, -0.08, 0.12, 0.66, 0.08, AZUL_CLARO);     // torso
        caja(b, -0.08, 0.50, -0.095, 0.08, 0.60, -0.08, DORADO);       // insignia
        b.add(esfera(0.075, -0.15, 0.64, 0, AZUL));                    // hombreras
        b.add(esfera(0.075, 0.15, 0.64, 0, AZUL));
        caja(b, -0.035, 0.66, -0.035, 0.035, 0.70, 0.035, PIEL);       // cuello
        b.add(esfera(0.085, 0, 0.77, 0, PIEL));                        // cabeza
        caja(b, -0.09, 0.76, -0.02, 0.09, 0.87, 0.09, PELO);           // pelo (atrás y arriba)
        caja(b, -0.04, 0.70, 0.07, 0.04, 0.80, 0.11, PELO);            // coleta
        caja(b, 0.085, 0.75, -0.03, 0.105, 0.82, 0.03, METAL);         // auricular
        caja(b, 0.09, 0.82, -0.005, 0.10, 0.92, 0.005, VISOR);         // antena del auricular
        caja(b, -0.21, 0.42, -0.14, -0.15, 0.48, -0.02, METAL);        // pistola
        return b.build();
    }

    /** General: armadura pesada con hombreras doradas, cabeza descubierta, cañón y estandarte. */
    static Mesh rey() {
        MeshBuilder b = pedestal();
        piernas(b, 0.05, 0.14, 0.34, METAL_OSC);
        caja(b, -0.18, 0.32, -0.12, 0.18, 0.60, 0.12, AZUL);           // torso
        caja(b, -0.11, 0.36, -0.135, 0.11, 0.50, -0.12, METAL);        // placa del vientre
        caja(b, -0.06, 0.52, -0.135, 0.06, 0.58, -0.12, DORADO);       // insignia
        caja(b, -0.13, 0.40, 0.12, 0.13, 0.62, 0.20, METAL_OSC);       // mochila
        b.add(esfera(0.115, -0.21, 0.58, 0, DORADO));                  // hombreras doradas
        b.add(esfera(0.115, 0.21, 0.58, 0, DORADO));
        caja(b, -0.05, 0.60, -0.05, 0.05, 0.64, 0.05, METAL_OSC);      // cuello
        b.add(esfera(0.09, 0, 0.72, -0.01, PIEL));                     // cabeza
        caja(b, -0.085, 0.76, -0.06, 0.085, 0.81, 0.08, PELO);         // pelo corto
        caja(b, 0.08, 0.38, -0.34, 0.17, 0.48, 0.02, METAL);           // cañón
        caja(b, 0.10, 0.40, -0.42, 0.15, 0.46, -0.34, METAL_OSC);
        caja(b, -0.10, 0.60, 0.15, -0.08, 1.02, 0.17, METAL);          // mástil del estandarte
        caja(b, -0.08, 0.86, 0.155, 0.08, 1.00, 0.165, ROJO);          // estandarte
        return b.build();
    }

    // ------------------------------------------------------------------ Piezas comunes

    /** Pedestal común, sin color propio: toma el color del bando (marfil o ébano). */
    static MeshBuilder pedestal() {
        return new MeshBuilder().add(MeshBuilder.lathe(new double[][]{
                {0, 0}, {0.36, 0}, {0.36, 0.05}, {0.33, 0.08}, {0.30, 0.10}, {0, 0.10}}, 16, BANDO));
    }

    /** Dos piernas de caja, de x = ±dentro a ±fuera, desde el pedestal hasta {@code alto}. */
    static void piernas(MeshBuilder b, double dentro, double fuera, double alto, Color c) {
        caja(b, -fuera, 0.10, -0.06, -dentro, alto, 0.06, c);
        caja(b, dentro, 0.10, -0.06, fuera, alto, 0.06, c);
        caja(b, -fuera - 0.01, 0.10, -0.09, -dentro + 0.01, 0.15, 0.06, METAL_OSC);   // botas
        caja(b, dentro - 0.01, 0.10, -0.09, fuera + 0.01, 0.15, 0.06, METAL_OSC);
    }

    static void caja(MeshBuilder b, double x0, double y0, double z0, double x1, double y1, double z1, Color c) {
        b.add(MeshBuilder.box(x0, y0, z0, x1, y1, z1, c, true));
    }

    static Mesh esfera(double r, double cx, double cy, double cz, Color c) {
        int n = 8;
        double[][] perfil = new double[n + 1][];
        for (int i = 0; i <= n; i++) {
            double a = -Math.PI / 2 + Math.PI * i / n;
            perfil[i] = new double[]{(i == 0 || i == n) ? 0 : Math.cos(a), Math.sin(a)};
        }
        Mesh unidad = MeshBuilder.lathe(perfil, 12, c);
        UnaryOperator<Vec3> t = p -> new Vec3(p.x() * r + cx, p.y() * r + cy, p.z() * r + cz);
        return unidad.transformed(t, null);
    }

    private static void guardar(Path dir, String nombre, Mesh m) throws Exception {
        String obj = ObjIO.write(m).replace("# chess3d-normalized",
                "# Set GALÁCTICO secreto para ajedrez 3D (diseño original). Se desbloquea con el código Konami.");
        Files.writeString(dir.resolve(nombre), obj);
        System.out.println(nombre + ": " + m.faces().size() + " caras");
    }
}
