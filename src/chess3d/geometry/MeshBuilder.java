package chess3d.geometry;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/** Fábrica de formas básicas: cajas, sólidos de revolución (torno) y extrusiones. */
public final class MeshBuilder {

    private final List<Face> faces = new ArrayList<>();

    public MeshBuilder add(Mesh m)  { faces.addAll(m.faces()); return this; }
    public MeshBuilder add(Face f)  { faces.add(f); return this; }
    public Mesh build()             { return new Mesh(faces); }

    /** Caja alineada a los ejes. Pasa {@code includeBottom=false} para ahorrar caras ocultas. */
    public static Mesh box(double x0, double y0, double z0, double x1, double y1, double z1,
                           Color c, boolean includeBottom) {
        MeshBuilder b = new MeshBuilder();
        b.add(new Face(c, v(x0, y1, z0), v(x0, y1, z1), v(x1, y1, z1), v(x1, y1, z0))); // arriba
        if (includeBottom)
            b.add(new Face(c, v(x0, y0, z0), v(x1, y0, z0), v(x1, y0, z1), v(x0, y0, z1))); // abajo
        b.add(new Face(c, v(x0, y0, z1), v(x1, y0, z1), v(x1, y1, z1), v(x0, y1, z1)));     // +z
        b.add(new Face(c, v(x0, y0, z0), v(x0, y1, z0), v(x1, y1, z0), v(x1, y0, z0)));     // -z
        b.add(new Face(c, v(x1, y0, z0), v(x1, y1, z0), v(x1, y1, z1), v(x1, y0, z1)));     // +x
        b.add(new Face(c, v(x0, y0, z0), v(x0, y0, z1), v(x0, y1, z1), v(x0, y1, z0)));     // -x
        return b.build();
    }

    /**
     * Sólido de revolución (como en un torno). {@code profile} es una lista de pares
     * {radio, altura} de abajo hacia arriba. No añade tapas: para cerrar el sólido, empieza
     * o termina el perfil con radio 0 (o usa {@link #lathe(double[][], int, Color, boolean)}).
     */
    public static Mesh lathe(double[][] profile, int segments, Color c) {
        return lathe(profile, segments, c, false);
    }

    /** Igual que {@link #lathe(double[][], int, Color)} pero puede cerrar los extremos con tapas. */
    public static Mesh lathe(double[][] profile, int segments, Color c, boolean caps) {
        MeshBuilder b = new MeshBuilder();
        int n = profile.length;
        for (int i = 0; i < n - 1; i++) {
            double r0 = profile[i][0], y0 = profile[i][1];
            double r1 = profile[i + 1][0], y1 = profile[i + 1][1];
            if (r0 == 0 && r1 == 0) continue;
            for (int j = 0; j < segments; j++) {
                double a0 = 2 * Math.PI * j / segments;
                double a1 = 2 * Math.PI * (j + 1) / segments;
                Vec3 p00 = ring(r0, y0, a0), p10 = ring(r1, y1, a0);
                Vec3 p11 = ring(r1, y1, a1), p01 = ring(r0, y0, a1);
                if (r0 == 0)      b.add(new Face(c, p00, p10, p11));
                else if (r1 == 0) b.add(new Face(c, p00, p10, p01));
                else              b.add(new Face(c, p00, p10, p11, p01));
            }
        }
        if (caps && profile[0][0] > 0)     b.add(cap(profile[0][0], profile[0][1], segments, c, false));
        if (caps && profile[n - 1][0] > 0) b.add(cap(profile[n - 1][0], profile[n - 1][1], segments, c, true));
        return b.build();
    }

    /**
     * Extruye una silueta 2D (puntos {x, y} en orden antihorario) a lo largo del eje Z,
     * con grosor {@code depth} centrado en z=0. Sirve para formas no redondas (el caballo).
     */
    public static Mesh extrude(double[][] outline, double depth, Color c) {
        MeshBuilder b = new MeshBuilder();
        int n = outline.length;
        double zf = depth / 2, zb = -depth / 2;
        Vec3[] front = new Vec3[n], back = new Vec3[n];
        for (int i = 0; i < n; i++) {
            front[i] = v(outline[i][0], outline[i][1], zf);
            back[n - 1 - i] = v(outline[i][0], outline[i][1], zb);
        }
        b.add(new Face(c, front));
        b.add(new Face(c, back));
        for (int i = 0; i < n; i++) {
            int k = (i + 1) % n;
            b.add(new Face(c,
                    v(outline[i][0], outline[i][1], zb), v(outline[k][0], outline[k][1], zb),
                    v(outline[k][0], outline[k][1], zf), v(outline[i][0], outline[i][1], zf)));
        }
        return b.build();
    }

    private static Face cap(double r, double y, int segments, Color c, boolean top) {
        Vec3[] pts = new Vec3[segments];
        for (int j = 0; j < segments; j++) {
            double a = 2 * Math.PI * j / segments;
            pts[top ? segments - 1 - j : j] = ring(r, y, a);
        }
        return new Face(c, pts);
    }

    private static Vec3 ring(double r, double y, double a) {
        return new Vec3(r * Math.cos(a), y, r * Math.sin(a));
    }

    private static Vec3 v(double x, double y, double z) { return new Vec3(x, y, z); }
}
