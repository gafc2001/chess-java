package chess3d.api;

/** Se avisa cuando el usuario hace clic en una casilla (o en la pieza que está sobre ella). */
@FunctionalInterface
public interface SquareClickListener {
    void onSquareClicked(Square square);
}
