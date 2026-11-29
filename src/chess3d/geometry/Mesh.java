package chess3d.geometry;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.UnaryOperator;

/** Conjunto de caras. Inmutable una vez construido. */
public final class Mesh {
    private final List<Face> faces;
    private final boolean doubleSided;

    public Mesh(List<Face> faces) { this(faces, false); }

    /**
     * @param doubleSided {@code true} para modelos importados cuyas caras pueden venir con la
     *                    orientación invertida: se dibujan por ambos lados en vez de ocultar las traseras.
     */
    public Mesh(List<Face> faces, boolean doubleSided) {
        this.faces = Collections.unmodifiableList(new ArrayList<>(faces));
        this.doubleSided = doubleSided;
    }

    public List<Face> faces()      { return faces; }
    public boolean isDoubleSided() { return doubleSided; }

    /** Devuelve una copia movida/rotada y recoloreada ({@code color == null} conserva los colores). */
    public Mesh transformed(UnaryOperator<Vec3> f, Color color) {
        List<Face> out = new ArrayList<>(faces.size());
        for (Face face : faces) out.add(face.transformed(f, color == null ? face.color : color));
        return new Mesh(out, doubleSided);
    }

    public Mesh translated(Vec3 offset, Color color) {
        return transformed(p -> p.add(offset), color);
    }

    /** Caja que envuelve la malla: {minX, minY, minZ, maxX, maxY, maxZ}. */
    public double[] bounds() {
        double[] b = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE,
                      -Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (Face f : faces) for (Vec3 p : f.points) {
            b[0] = Math.min(b[0], p.x()); b[1] = Math.min(b[1], p.y()); b[2] = Math.min(b[2], p.z());
            b[3] = Math.max(b[3], p.x()); b[4] = Math.max(b[4], p.y()); b[5] = Math.max(b[5], p.z());
        }
        return b;
    }
}
