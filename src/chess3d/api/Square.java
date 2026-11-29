package chess3d.api;

/**
 * Casilla del tablero. {@code file} 0..7 = columnas a..h, {@code rank} 0..7 = filas 1..8.
 * Ejemplo: e4 = new Square(4, 3).
 */
public record Square(int file, int rank) {

    public Square {
        if (file < 0 || file > 7 || rank < 0 || rank > 7)
            throw new IllegalArgumentException("Casilla fuera del tablero: " + file + "," + rank);
    }

    /** Crea una casilla a partir de notación algebraica, por ejemplo "e4". */
    public static Square of(String algebraic) {
        String s = algebraic.trim().toLowerCase();
        if (s.length() != 2) throw new IllegalArgumentException("Casilla no válida: " + algebraic);
        return new Square(s.charAt(0) - 'a', s.charAt(1) - '1');
    }

    public int index() { return rank * 8 + file; }

    public static Square fromIndex(int index) { return new Square(index % 8, index / 8); }

    public boolean isLight() { return (file + rank) % 2 == 1; }

    @Override public String toString() { return "" + (char) ('a' + file) + (char) ('1' + rank); }
}
