# Ajedrez 3D en Java Swing — módulo `chess3d`

Tablero y piezas en 3D dibujados con **Java Swing puro** (sin librerías externas, Java 17+).
El módulo **no conoce las reglas del ajedrez**: solo dibuja y avisa de los clics.
Para usarlo en otro proyecto, copia la carpeta `src/chess3d`.

## Estructura

```
src/
├── chess3d/                    ← EL MÓDULO (lo que se copia)
│   ├── Board3DService.java     ← punto de entrada: lo único que usa tu código
│   ├── api/                    ← tipos públicos: Square, PieceType, PieceColor, tema, listener
│   ├── geometry/               ← motor 3D: Vec3, Face, Mesh, MeshBuilder (cajas, torno, extrusión)
│   ├── pieces/PieceDesign.java ← diseño de las fichas (base común + perfil de cada ficha)
│   └── render/Board3DPanel.java← JPanel con cámara, luz, render y selección con el ratón
└── demo/Demo3D.java            ← ejemplo de uso (no forma parte del módulo)
```

## Compilar y ejecutar la demo

```powershell
javac -encoding UTF-8 -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
java -cp out demo.Demo3D
```

Controles: arrastrar = girar, rueda = zoom, clic = seleccionar/mover.

## Conectarlo con tu lógica

```java
Board3DService board = new Board3DService();          // o new Board3DService(Board3DTheme.marble())
frame.add(board.getComponent());

board.loadFen(miJuego.toFen());                       // la vía más simple: tu lógica genera un FEN
// o pieza a pieza:
board.setPiece(new Square(4, 0), PieceType.KING, PieceColor.WHITE);   // e1

board.onSquareClicked(sq -> {
    // tu lógica valida; luego actualizas la vista:
    board.setSelected(sq);
    board.setHighlights(misJugadasLegalesDesde(sq));  // List<Square>
});
```

`Square(file, rank)`: `file` 0..7 = a..h, `rank` 0..7 = 1..8.

## Cambiar el diseño de las fichas

En `pieces/PieceDesign.java`:
- `FOOT` y `RING`: la base común → cambiarlas modifica **todas** las fichas.
- `bodyProfile(...)`: perfil `{radio, altura}` de cada ficha, girado como en un torno.
- `KNIGHT_HEAD`: silueta 2D del caballo (se extruye).
- Colores: crea tu propio `Board3DTheme`.

## Fichas con modelos 3D propios

```java
Mesh modelo = Board3DService.importModel(Path.of("mi_rey.obj"));   // simplifica, pone de pie y centra
board.setCustomPieceModel(PieceType.KING, modelo);                 // un modelo por tipo, ambos bandos
board.setCustomPieceModel(PieceType.KING, PieceColor.BLACK, otro); // o uno distinto por bando
board.removeCustomPieceModel(PieceType.KING);                      // vuelve al diseño predeterminado
board.removeCustomPieceModel(PieceType.KING, PieceColor.BLACK);    // solo en ese bando
String obj = Board3DService.exportModel(modelo);                   // texto OBJ listo para guardar
```

- Formato: Wavefront `.obj` (Blender, Tinkercad…). Máximo 30 MB; se simplifica a ≤ 900 caras.
- Si el modelo viene con Z hacia arriba se endereza solo. Se escala a la altura de esa ficha.
- Colores: se conservan los del modelo (colores de vértice `v x y z r g b` o materiales `.mtl` con `Kd`, buscado junto al .obj). Las caras sin color toman el color del bando y, en negras, los colores se oscurecen (`PieceDesign.BLACK_SIDE_SHADE`). Las negras se giran 180° para mirar al rival.

## Set inca pintado

`resources/modelos_ejemplo/inca/` incluye un set original de temática inca (guerrero, llama, sacerdote con tumi, templo, Coya y Sapa Inca) con colores. Se genera con `tools/GeneradorSetInca.java`.
