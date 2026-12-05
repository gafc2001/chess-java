package chess3d.pieces;

import chess3d.api.PieceColor;
import chess3d.api.PieceType;
import chess3d.geometry.Mesh;
import chess3d.geometry.MeshBuilder;

import java.awt.Color;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Diseño único de pieza ("estilo Staunton simplificado") aplicado a las 6 fichas.
 *
 * <p>Todas comparten la misma BASE (pie + anillo dorado). Lo que cambia entre fichas es solo
 * el CUERPO, definido como un perfil {radio, altura} que se gira en torno al eje vertical.
 * Para cambiar el aspecto de todas las fichas a la vez, edita {@link #FOOT} y {@link #RING}.
 * Para cambiar una ficha concreta, edita su perfil en {@link #bodyProfile}.
 *
 * <p>Unidades: una casilla mide 1×1. Las piezas se construyen centradas en el origen
 * apoyadas en y=0; el render las coloca en su casilla.
 */
public final class PieceDesign {

    /** Número de lados del torno: más = más redondo pero más lento. */
    private static final int SEGMENTS = 20;

    /** Pie común a todas las fichas. */
    private static final double[][] FOOT = {
            {0.36, 0.00}, {0.36, 0.05}, {0.34, 0.08}, {0.31, 0.09}
    };

    /** Anillo decorativo común (en color de acento). */
    private static final double[][] RING = {
            {0.31, 0.09}, {0.30, 0.12}, {0.27, 0.13}
    };

    /** Altura donde empieza el cuerpo de cada ficha. */
    private static final double BODY_START = 0.13;

    private final Color white;
    private final Color black;
    private final Color accent;
    private final Map<PieceColor, Map<PieceType, Mesh>> cache = new EnumMap<>(PieceColor.class);
    /** Formas personalizadas (una como máximo por bando y tipo de ficha), ya preparadas con altura 1. */
    private final Map<PieceColor, Map<PieceType, Mesh>> customShapes = new EnumMap<>(Map.of(
            PieceColor.WHITE, new EnumMap<>(PieceType.class),
            PieceColor.BLACK, new EnumMap<>(PieceType.class)));

    /** Altura de cada ficha en el diseño predeterminado; los modelos personalizados se escalan a ella. */
    private static final Map<PieceType, Double> HEIGHT = Map.of(
            PieceType.PAWN, 0.67, PieceType.ROOK, 0.80, PieceType.KNIGHT, 0.95,
            PieceType.BISHOP, 0.99, PieceType.QUEEN, 1.05, PieceType.KING, 1.24);
    /** Ancho máximo de una ficha personalizada para que no invada las casillas vecinas. */
    private static final double MAX_WIDTH = 0.80;

    public PieceDesign(Color white, Color black, Color accent) {
        this.white = white;
        this.black = black;
        this.accent = accent;
    }

    /** Malla de la ficha (en caché: se construye una sola vez por tipo y color). */
    public Mesh mesh(PieceType type, PieceColor color) {
        return cache.computeIfAbsent(color, c -> new EnumMap<>(PieceType.class))
                    .computeIfAbsent(type, t -> build(t, color));
    }

    /**
     * Sustituye la forma de un tipo de ficha por un modelo propio (por ejemplo, leído con
     * {@link chess3d.geometry.ObjIO}) en ambos bandos, pintado con el color de cada uno.
     * Solo uno por bando y tipo: llamarlo otra vez reemplaza el anterior.
     */
    public void setCustomShape(PieceType type, Mesh shape) {
        for (PieceColor color : PieceColor.values()) setCustomShape(type, color, shape);
    }

    /** Igual que {@link #setCustomShape(PieceType, Mesh)} pero solo para un bando. */
    public void setCustomShape(PieceType type, PieceColor color, Mesh shape) {
        customShapes.get(color).put(type, shape);
        invalidate(type, color);
    }

    /** Vuelve al diseño predeterminado para ese tipo de ficha en ambos bandos. */
    public void clearCustomShape(PieceType type) {
        for (PieceColor color : PieceColor.values()) clearCustomShape(type, color);
    }

    /** Vuelve al diseño predeterminado para ese tipo de ficha en un bando. */
    public void clearCustomShape(PieceType type, PieceColor color) {
        customShapes.get(color).remove(type);
        invalidate(type, color);
    }

    public boolean hasCustomShape(PieceType type, PieceColor color) {
        return customShapes.get(color).containsKey(type);
    }

    /** Copia las formas personalizadas de otro diseño (útil al cambiar de tema). */
    public void copyCustomShapesFrom(PieceDesign other) {
        for (PieceColor color : PieceColor.values()) customShapes.get(color).putAll(other.customShapes.get(color));
        cache.clear();
    }

    private void invalidate(PieceType type, PieceColor color) {
        Map<PieceType, Mesh> m = cache.get(color);
        if (m != null) m.remove(type);
    }

    private Mesh buildCustom(PieceType type, PieceColor color, Color body) {
        Mesh shape = customShapes.get(color).get(type);
        double[] b = shape.bounds();
        double height = Math.max(1e-6, b[4] - b[1]);
        double width = Math.max(b[3] - b[0], b[5] - b[2]);
        double s = HEIGHT.get(type) / height;
        if (width * s > MAX_WIDTH) s = MAX_WIDTH / width;
        double scale = s, cx = (b[0] + b[3]) / 2, cz = (b[2] + b[5]) / 2, y0 = b[1];
        // Las negras se giran 180° para que ambos bandos se miren de frente
        double turn = color == PieceColor.BLACK ? Math.PI : 0;
        return shape.mapped(p -> new chess3d.geometry.Vec3(
                (p.x() - cx) * scale, (p.y() - y0) * scale, (p.z() - cz) * scale).rotateY(turn),
                c -> paint(c, color, body));
    }

    /**
     * Cuánto se oscurecen los colores propios de un modelo pintado en el bando negro (0 = nada,
     * 1 = todo del color del bando). Así los dos bandos se distinguen aunque usen el mismo modelo.
     */
    public static final double BLACK_SIDE_SHADE = 0.45;

    /** Color final de una cara: sin color propio → color del bando; pintada → su color (oscurecido en negras). */
    private static Color paint(Color own, PieceColor side, Color body) {
        if (own == null) return body;
        if (side == PieceColor.WHITE) return own;
        double t = BLACK_SIDE_SHADE;
        return new Color(
                (int) (own.getRed() + (body.getRed() - own.getRed()) * t),
                (int) (own.getGreen() + (body.getGreen() - own.getGreen()) * t),
                (int) (own.getBlue() + (body.getBlue() - own.getBlue()) * t));
    }

    private Mesh build(PieceType type, PieceColor color) {
        Color body = color == PieceColor.WHITE ? white : black;
        if (hasCustomShape(type, color)) return buildCustom(type, color, body);
        MeshBuilder b = new MeshBuilder();

        // 1) Base común
        b.add(MeshBuilder.lathe(closeBottom(FOOT), SEGMENTS, body));
        b.add(MeshBuilder.lathe(RING, SEGMENTS, accent));

        // 2) Cuerpo propio de la ficha
        b.add(MeshBuilder.lathe(bodyProfile(type), SEGMENTS, body));

        // 3) Adornos que no son redondos
        switch (type) {
            case KING -> {
                b.add(MeshBuilder.box(-0.035, 1.00, -0.035, 0.035, 1.24, 0.035, accent, false));
                b.add(MeshBuilder.box(-0.10, 1.10, -0.035, 0.10, 1.16, 0.035, accent, true));
            }
            case ROOK -> {
                double s = 0.055, r = 0.16, y0 = 0.72, y1 = 0.80;
                for (double[] p : new double[][]{{r, 0}, {-r, 0}, {0, r}, {0, -r}})
                    b.add(MeshBuilder.box(p[0] - s, y0, p[1] - s, p[0] + s, y1, p[1] + s, body, false));
            }
            case KNIGHT -> {
                // Cabeza de caballo extruida, mirando hacia el rival y algo girada para verse de perfil
                double angle = (color == PieceColor.WHITE ? Math.PI / 2 : -Math.PI / 2) - 0.7;
                Mesh head = MeshBuilder.extrude(KNIGHT_HEAD, 0.26, body);
                b.add(head.transformed(p -> p.rotateY(angle), null));
                Mesh eye = MeshBuilder.box(0.12, 0.70, -0.135, 0.17, 0.74, 0.135, accent, false);
                b.add(eye.transformed(p -> p.rotateY(angle), null));
            }
            default -> { }
        }
        return b.build();
    }

    /** Perfiles {radio, altura} de abajo a arriba. Todos empiezan en el radio del anillo. */
    private static double[][] bodyProfile(PieceType type) {
        List<double[]> p = new ArrayList<>();
        p.add(new double[]{0.27, BODY_START});
        switch (type) {
            case PAWN -> {
                add(p, 0.24, 0.16, 0.16, 0.22, 0.12, 0.30, 0.10, 0.38,
                       0.17, 0.41, 0.17, 0.43, 0.09, 0.45);
                sphere(p, 0.55, 0.12);
            }
            case ROOK -> add(p, 0.24, 0.17, 0.19, 0.24, 0.17, 0.55, 0.23, 0.60,
                               0.23, 0.72, 0.0, 0.72);
            case KNIGHT -> add(p, 0.25, 0.17, 0.22, 0.22, 0.0, 0.22);
            case BISHOP -> {
                add(p, 0.24, 0.17, 0.15, 0.24, 0.11, 0.40, 0.09, 0.55,
                       0.16, 0.58, 0.16, 0.60, 0.08, 0.62,
                       0.12, 0.68, 0.14, 0.75, 0.12, 0.83, 0.07, 0.89, 0.025, 0.92);
                sphere(p, 0.955, 0.04);
            }
            case QUEEN -> {
                add(p, 0.25, 0.17, 0.16, 0.25, 0.11, 0.45, 0.09, 0.66,
                       0.17, 0.70, 0.17, 0.72, 0.10, 0.74,
                       0.13, 0.81, 0.19, 0.91, 0.16, 0.93, 0.07, 0.94);
                sphere(p, 0.99, 0.055);
            }
            case KING -> add(p, 0.25, 0.17, 0.17, 0.26, 0.12, 0.48, 0.10, 0.72,
                               0.18, 0.76, 0.18, 0.78, 0.10, 0.80,
                               0.15, 0.92, 0.17, 0.98, 0.0, 1.00);
        }
        return p.toArray(new double[0][]);
    }

    /** Silueta del caballo {x, y} en sentido antihorario; el hocico apunta a +x. */
    private static final double[][] KNIGHT_HEAD = {
            {-0.20, 0.21}, {0.18, 0.21}, {0.14, 0.32}, {0.06, 0.45},
            {0.10, 0.54}, {0.27, 0.59}, {0.30, 0.67}, {0.22, 0.76},
            {0.12, 0.86}, {0.06, 0.95}, {0.00, 0.88}, {-0.10, 0.86},
            {-0.18, 0.76}, {-0.22, 0.60}, {-0.22, 0.40}
    };

    private static void add(List<double[]> p, double... rh) {
        for (int i = 0; i < rh.length; i += 2) p.add(new double[]{rh[i], rh[i + 1]});
    }

    /** Añade el resto de una esfera hasta cerrarla arriba en el eje. */
    private static void sphere(List<double[]> p, double cy, double r) {
        int steps = 8;
        double startY = p.get(p.size() - 1)[1];
        double a0 = Math.asin(Math.max(-1, Math.min(1, (startY - cy) / r)));
        for (int i = 0; i <= steps; i++) {
            double a = a0 + (Math.PI / 2 - a0) * i / steps;
            double radius = i == steps ? 0 : r * Math.cos(a);
            p.add(new double[]{radius, cy + r * Math.sin(a)});
        }
    }

    /** Cierra el pie por debajo (radio 0) para que la ficha sea sólida. */
    private static double[][] closeBottom(double[][] profile) {
        double[][] out = new double[profile.length + 1][];
        out[0] = new double[]{0, 0};
        System.arraycopy(profile, 0, out, 1, profile.length);
        return out;
    }
}
