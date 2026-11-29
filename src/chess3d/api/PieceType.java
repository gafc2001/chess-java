package chess3d.api;

/** Tipos de pieza propios del módulo 3D (no dependen de la lógica de tu juego). */
public enum PieceType {
    KING('k'), QUEEN('q'), ROOK('r'), BISHOP('b'), KNIGHT('n'), PAWN('p');

    private final char fen;

    PieceType(char fen) { this.fen = fen; }

    /** Letra FEN en minúscula (k, q, r, b, n, p). */
    public char fenChar() { return fen; }

    public static PieceType fromFenChar(char c) {
        char l = Character.toLowerCase(c);
        for (PieceType t : values()) if (t.fen == l) return t;
        throw new IllegalArgumentException("Letra de pieza no válida: " + c);
    }
}
