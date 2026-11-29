package chess3d.api;

import java.awt.Color;

/** Colores del tablero y de las piezas. Crea el tuyo o usa uno de los predefinidos. */
public record Board3DTheme(
        Color lightSquare,
        Color darkSquare,
        Color frame,
        Color frameText,
        Color whitePiece,
        Color blackPiece,
        Color accent,
        Color selection,
        Color highlight,
        Color backgroundTop,
        Color backgroundBottom) {

    /** Madera clásica con piezas marfil y ébano y adornos dorados. */
    public static Board3DTheme classicWood() {
        return new Board3DTheme(
                new Color(238, 214, 176),
                new Color(150, 98, 60),
                new Color(92, 54, 30),
                new Color(235, 205, 160),
                new Color(240, 232, 214),
                new Color(48, 44, 46),
                new Color(212, 170, 70),
                new Color(255, 210, 60),
                new Color(90, 200, 120),
                new Color(40, 46, 60),
                new Color(14, 16, 22));
    }

    /** Mármol frío, estilo moderno. */
    public static Board3DTheme marble() {
        return new Board3DTheme(
                new Color(228, 230, 235),
                new Color(96, 110, 128),
                new Color(40, 44, 52),
                new Color(200, 205, 215),
                new Color(245, 245, 248),
                new Color(30, 32, 38),
                new Color(150, 190, 230),
                new Color(255, 200, 80),
                new Color(100, 180, 255),
                new Color(50, 56, 70),
                new Color(18, 20, 26));
    }
}
