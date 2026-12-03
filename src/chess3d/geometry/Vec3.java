package chess3d.geometry;

/** Vector 3D inmutable (x a la derecha, y hacia arriba, z hacia el jugador blanco). */
public record Vec3(double x, double y, double z) {

    public static final Vec3 ZERO = new Vec3(0, 0, 0);
    public static final Vec3 UP = new Vec3(0, 1, 0);

    public Vec3 add(Vec3 o)        { return new Vec3(x + o.x, y + o.y, z + o.z); }
    public Vec3 sub(Vec3 o)        { return new Vec3(x - o.x, y - o.y, z - o.z); }
    public Vec3 scale(double s)    { return new Vec3(x * s, y * s, z * s); }
    public double dot(Vec3 o)      { return x * o.x + y * o.y + z * o.z; }
    public double length()         { return Math.sqrt(dot(this)); }

    public Vec3 cross(Vec3 o) {
        return new Vec3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x);
    }

    public Vec3 normalize() {
        double l = length();
        return l == 0 ? this : scale(1.0 / l);
    }

    /** Rota alrededor del eje Y (radianes). */
    public Vec3 rotateY(double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new Vec3(x * c + z * s, y, -x * s + z * c);
    }
}
