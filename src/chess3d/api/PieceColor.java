package chess3d.api;

public enum PieceColor {
    WHITE, BLACK;

    public PieceColor opposite() { return this == WHITE ? BLACK : WHITE; }
}
