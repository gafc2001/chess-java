package chess3d.geometry;

import java.awt.Color;

/**
 * Cara plana de una malla. Los vértices van en orden antihorario visto desde fuera,
 * así la normal apunta hacia afuera (se usa para luz y para ocultar caras traseras).
 */
public final class Face {
    public final Vec3[] points;
    public final Color color;
    public final Vec3 normal;
    public final Vec3 center;

    public Face(Color color, Vec3... points) {
        this.points = points;
        this.color = color;
        this.normal = newellNormal(points);
        Vec3 c = Vec3.ZERO;
        for (Vec3 p : points) c = c.add(p);
        this.center = c.scale(1.0 / points.length);
    }

    /** Método de Newell: robusto con polígonos cóncavos o con vértices repetidos. */
    private static Vec3 newellNormal(Vec3[] p) {
        double nx = 0, ny = 0, nz = 0;
        for (int i = 0; i < p.length; i++) {
            Vec3 a = p[i], b = p[(i + 1) % p.length];
            nx += (a.y() - b.y()) * (a.z() + b.z());
            ny += (a.z() - b.z()) * (a.x() + b.x());
            nz += (a.x() - b.x()) * (a.y() + b.y());
        }
        return new Vec3(nx, ny, nz).normalize();
    }

    public Face transformed(java.util.function.UnaryOperator<Vec3> f, Color newColor) {
        Vec3[] q = new Vec3[points.length];
        for (int i = 0; i < q.length; i++) q[i] = f.apply(points[i]);
        return new Face(newColor, q);
    }
}
