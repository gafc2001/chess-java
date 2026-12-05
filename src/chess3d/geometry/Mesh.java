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

    /**
     * Copia movida/rotada en la que cada cara recibe el color que devuelve {@code colorFn}
     * a partir de su color actual (que puede ser {@code null} = "sin color propio").
     */
    public Mesh mapped(UnaryOperator<Vec3> f, UnaryOperator<Color> colorFn) {
        List<Face> out = new ArrayList<>(faces.size());
        for (Face face : faces) out.add(face.transformed(f, colorFn.apply(face.color)));
        return new Mesh(out, doubleSided);
    }

    /** {@code true} si alguna cara trae color propio (por ejemplo, un modelo pintado). */
    public boolean hasOwnColors() {
        for (Face f : faces) if (f.color != null) return true;
        return false;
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
