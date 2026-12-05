package chess3d.render;

import chess3d.api.Board3DTheme;
import chess3d.api.PieceColor;
import chess3d.api.PieceType;
import chess3d.api.Square;
import chess3d.api.SquareClickListener;
import chess3d.geometry.Face;
import chess3d.geometry.Mesh;
import chess3d.geometry.MeshBuilder;
import chess3d.geometry.Vec3;
import chess3d.pieces.PieceDesign;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Componente Swing que dibuja el tablero 3D con un motor de render propio
 * (proyección en perspectiva + algoritmo del pintor). No necesita librerías externas.
 *
 * <p>Controles: arrastrar con el ratón = girar la cámara, rueda = zoom, clic = elegir casilla.
 * Todos los métodos deben llamarse desde el hilo de Swing (EDT).
 */
public class Board3DPanel extends JPanel {

    private static final Vec3 LIGHT = new Vec3(-0.5, 1.0, 0.7).normalize();
    private static final double LIFT_SELECTED = 0.18;

    private Board3DTheme theme;
    private PieceDesign design;
    private Mesh frameMesh;

    private final Map<Square, PieceType> types = new HashMap<>();
    private final Map<Square, PieceColor> colors = new HashMap<>();
    private final Set<Square> highlights = new HashSet<>();
    private Square selected;
    private Square hover;
    private final List<SquareClickListener> listeners = new CopyOnWriteArrayList<>();

    // Cámara orbital
    private double yaw = 0;                      // 0 = vista desde las blancas
    private double pitch = Math.toRadians(52);
    private double distance = 13.5;

    // Estado calculado en cada frame
    private Vec3 cam, forward, right, up;
    private double focal, cx, cy;
    private final List<Hit> hits = new ArrayList<>();

    private record Hit(Shape shape, int squareIndex) { }
    private record Visible(Face face, double depth, boolean flip) { }
    /** Malla colocada en una casilla, con la malla base y la elevación con que se calculó. */
    private record Placed(Mesh base, double lift, Mesh mesh) { }

    // Cachés de render: evitan crear miles de objetos en cada frame al girar la cámara
    private final Map<Square, Placed> placedCache = new HashMap<>();
    private final Map<Integer, Font> labelFonts = new HashMap<>();
    private final List<Visible> visibleBuffer = new ArrayList<>();

    /** {@code true} mientras se gira, se hace zoom o se mueve el ratón: se dibuja en calidad rápida. */
    private boolean interacting;
    /** Al quedarse quieto este tiempo, se vuelve a dibujar en calidad completa. */
    private final Timer fullQuality = new Timer(150, e -> { interacting = false; repaint(); });

    /** Pasa a calidad rápida y programa el repintado en calidad completa. */
    private void fastFrame() {
        interacting = true;
        fullQuality.restart();
        repaint();
    }

    public Board3DPanel(Board3DTheme theme) {
        setPreferredSize(new Dimension(820, 680));
        setTheme(theme);
        installMouse();
    }

    // ------------------------------------------------------------------ API

    public void setTheme(Board3DTheme theme) {
        this.theme = theme;
        PieceDesign old = this.design;
        this.design = new PieceDesign(theme.whitePiece(), theme.blackPiece(), theme.accent());
        if (old != null) design.copyCustomShapesFrom(old);
        this.frameMesh = buildFrame(theme);
        repaint();
    }

    /** Usa un modelo propio para ese tipo de ficha en ambos bandos. */
    public void setCustomShape(PieceType type, Mesh shape) {
        design.setCustomShape(type, shape);
        repaint();
    }

    /** Usa un modelo propio para ese tipo de ficha en un bando (uno por bando y tipo). */
    public void setCustomShape(PieceType type, PieceColor color, Mesh shape) {
        design.setCustomShape(type, color, shape);
        repaint();
    }

    public void clearCustomShape(PieceType type) {
        design.clearCustomShape(type);
        repaint();
    }

    public void clearCustomShape(PieceType type, PieceColor color) {
        design.clearCustomShape(type, color);
        repaint();
    }

    public boolean hasCustomShape(PieceType type, PieceColor color) { return design.hasCustomShape(type, color); }

    public void setPiece(Square sq, PieceType type, PieceColor color) {
        types.put(sq, type);
        colors.put(sq, color);
        repaint();
    }

    public void removePiece(Square sq) {
        types.remove(sq);
        colors.remove(sq);
        repaint();
    }

    public void clearPieces() {
        types.clear();
        colors.clear();
        repaint();
    }

    public PieceType pieceTypeAt(Square sq)   { return types.get(sq); }
    public PieceColor pieceColorAt(Square sq) { return colors.get(sq); }

    public void setSelected(Square sq) { selected = sq; repaint(); }
    public Square getSelected()        { return selected; }

    public void setHighlights(Iterable<Square> squares) {
        highlights.clear();
        if (squares != null) for (Square s : squares) highlights.add(s);
        repaint();
    }

    public void addSquareClickListener(SquareClickListener l)    { listeners.add(l); }
    public void removeSquareClickListener(SquareClickListener l) { listeners.remove(l); }

    /** Coloca la cámara detrás del bando indicado. */
    public void setViewFrom(PieceColor side) {
        yaw = side == PieceColor.WHITE ? 0 : Math.PI;
        repaint();
    }

    public void resetCamera() {
        pitch = Math.toRadians(52);
        distance = 13.5;
        repaint();
    }

    // ------------------------------------------------------------------ Render

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        // El antialiasing es ~2/3 del costo de un frame: mientras el usuario interactúa se dibuja
        // sin él (fluido) y al quedarse quieto se repinta una vez con calidad completa.
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                interacting ? RenderingHints.VALUE_ANTIALIAS_OFF : RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                interacting ? RenderingHints.VALUE_STROKE_DEFAULT : RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();

        g.setPaint(new GradientPaint(0, 0, theme.backgroundTop(), 0, h, theme.backgroundBottom()));
        g.fillRect(0, 0, w, h);

        updateCamera(w, h);
        hits.clear();
        g.setStroke(new BasicStroke(1f));

        // 1) Marco del tablero
        drawSorted(g, frameMesh, -1);

        // 2) Casillas (todas en el plano y=0, no hace falta ordenarlas)
        for (int i = 0; i < 64; i++) {
            Square sq = Square.fromIndex(i);
            Color c = sq.isLight() ? theme.lightSquare() : theme.darkSquare();
            if (highlights.contains(sq)) c = blend(c, theme.highlight(), 0.55);
            if (sq.equals(selected))     c = blend(c, theme.selection(), 0.60);
            if (sq.equals(hover))        c = blend(c, Color.WHITE, 0.18);
            double x0 = sq.file() - 4, z0 = 4 - sq.rank() - 1;
            Face f = new Face(c, new Vec3(x0, 0, z0), new Vec3(x0, 0, z0 + 1),
                                 new Vec3(x0 + 1, 0, z0 + 1), new Vec3(x0 + 1, 0, z0));
            drawFace(g, f, i);
        }

        // 3) Coordenadas en el marco
        drawLabels(g);

        // 4) Piezas, de la más lejana a la más cercana
        placedCache.keySet().retainAll(types.keySet());       // olvida casillas que quedaron vacías
        List<Square> order = new ArrayList<>(types.keySet());
        order.sort(Comparator.comparingDouble((Square s) -> depth(center(s))).reversed());
        for (Square sq : order) {
            drawSorted(g, placedMesh(sq), sq.index());
        }
        g.dispose();
    }

    /**
     * Malla de la ficha ya colocada en su casilla. Se reutiliza entre frames y solo se recalcula si
     * cambia la ficha, su diseño o si se selecciona/deselecciona: girar la cámara no crea mallas nuevas.
     */
    private Mesh placedMesh(Square sq) {
        Mesh base = design.mesh(types.get(sq), colors.get(sq));
        double lift = sq.equals(selected) ? LIFT_SELECTED : 0;
        Placed p = placedCache.get(sq);
        if (p == null || p.base != base || p.lift != lift) {
            p = new Placed(base, lift, base.translated(center(sq).add(new Vec3(0, lift, 0)), null));
            placedCache.put(sq, p);
        }
        return p.mesh;
    }

    private void updateCamera(int w, int h) {
        cam = new Vec3(distance * Math.cos(pitch) * Math.sin(yaw),
                       distance * Math.sin(pitch),
                       distance * Math.cos(pitch) * Math.cos(yaw));
        Vec3 target = new Vec3(0, -0.3, 0);
        forward = target.sub(cam).normalize();
        right = forward.cross(Vec3.UP).normalize();
        up = right.cross(forward);
        focal = Math.min(w, h) * 1.3;
        cx = w / 2.0;
        cy = h / 2.0;
    }

    private double depth(Vec3 p) { return p.sub(cam).dot(forward); }

    private void drawSorted(Graphics2D g, Mesh mesh, int squareIndex) {
        List<Face> faces = mesh.faces();
        boolean doubleSided = mesh.isDoubleSided();
        List<Visible> vis = visibleBuffer;      // se reutiliza: no se crea una lista por pieza y frame
        vis.clear();
        for (Face f : faces) {
            boolean back = f.normal.dot(cam.sub(f.center)) <= 0;
            if (back && !doubleSided) continue;                      // cara trasera
            vis.add(new Visible(f, depth(f.center), back));
        }
        vis.sort((a, b) -> Double.compare(b.depth, a.depth));
        for (Visible v : vis) drawFace(g, v.face, squareIndex, v.flip);
        vis.clear();                            // no retiene caras entre frames
    }

    private void drawFace(Graphics2D g, Face f, int squareIndex) {
        drawFace(g, f, squareIndex, false);
    }

    private void drawFace(Graphics2D g, Face f, int squareIndex, boolean flip) {
        Path2D.Double path = new Path2D.Double();
        for (int i = 0; i < f.points.length; i++) {
            Vec3 d = f.points[i].sub(cam);
            double z = d.dot(forward);
            if (z < 0.1) return;
            double sx = cx + focal * d.dot(right) / z;
            double sy = cy - focal * d.dot(up) / z;
            if (i == 0) path.moveTo(sx, sy); else path.lineTo(sx, sy);
        }
        path.closePath();
        Color c = shade(f, flip);
        g.setColor(c);
        g.fill(path);
        g.draw(path);           // tapa las finas grietas entre caras vecinas
        hits.add(new Hit(path, squareIndex));
    }

    /** Luz difusa + brillo especular (Blinn-Phong) + luz ambiente. */
    private Color shade(Face f, boolean flip) {
        Vec3 n = flip ? f.normal.scale(-1) : f.normal;
        Vec3 view = cam.sub(f.center).normalize();
        double diffuse = Math.max(0, n.dot(LIGHT));
        double head = Math.max(0, n.dot(view));
        Vec3 half = LIGHT.add(view).normalize();
        // Las caras horizontales (casillas, marco) brillan menos para no quemar el color
        double gloss = Math.abs(n.y()) > 0.99 ? 0.08 : 0.35;
        double spec = Math.pow(Math.max(0, n.dot(half)), 28) * gloss;
        double k = 0.30 + 0.55 * diffuse + 0.22 * head;
        return new Color(
                clamp(f.color.getRed() * k + 255 * spec),
                clamp(f.color.getGreen() * k + 255 * spec),
                clamp(f.color.getBlue() * k + 255 * spec));
    }

    private void drawLabels(Graphics2D g) {
        g.setColor(theme.frameText());
        for (int i = 0; i < 8; i++) {
            String file = String.valueOf((char) ('a' + i));
            String rank = String.valueOf(i + 1);
            drawText(g, file, new Vec3(i - 3.5, 0, 4.25));
            drawText(g, file, new Vec3(i - 3.5, 0, -4.25));
            drawText(g, rank, new Vec3(-4.25, 0, 3.5 - i));
            drawText(g, rank, new Vec3(4.25, 0, 3.5 - i));
        }
    }

    private void drawText(Graphics2D g, String s, Vec3 p) {
        Vec3 d = p.sub(cam);
        double z = d.dot(forward);
        if (z < 0.1) return;
        int size = (int) Math.max(8, focal * 0.30 / z);
        if (labelFonts.size() > 64) labelFonts.clear();       // tamaños de muchas ventanas/zooms: tope
        g.setFont(labelFonts.computeIfAbsent(size, t -> new Font(Font.SANS_SERIF, Font.BOLD, t)));
        FontMetrics fm = g.getFontMetrics();
        double sx = cx + focal * d.dot(right) / z;
        double sy = cy - focal * d.dot(up) / z;
        g.drawString(s, (float) (sx - fm.stringWidth(s) / 2.0), (float) (sy + fm.getAscent() / 2.5));
    }

    private static Mesh buildFrame(Board3DTheme t) {
        Color plinth = blend(t.frame(), Color.BLACK, 0.35);
        return new MeshBuilder()
                .add(MeshBuilder.box(-4.5, -0.35, -4.5, 4.5, -0.001, 4.5, t.frame(), false))
                .add(MeshBuilder.box(-4.7, -0.55, -4.7, 4.7, -0.35, 4.7, plinth, false))
                .build();
    }

    private static Vec3 center(Square s) {
        return new Vec3(s.file() - 3.5, 0, 3.5 - s.rank());
    }

    // ------------------------------------------------------------------ Ratón

    private void installMouse() {
        MouseAdapter m = new MouseAdapter() {
            private Point last;
            private boolean dragging;

            @Override public void mousePressed(MouseEvent e) { last = e.getPoint(); dragging = false; }

            @Override public void mouseDragged(MouseEvent e) {
                if (last == null) return;
                int dx = e.getX() - last.x, dy = e.getY() - last.y;
                if (!dragging && Math.abs(dx) + Math.abs(dy) < 4) return;
                dragging = true;
                yaw -= dx * 0.01;
                pitch = Math.max(Math.toRadians(12), Math.min(Math.toRadians(88), pitch + dy * 0.006));
                last = e.getPoint();
                fastFrame();
            }

            @Override public void mouseReleased(MouseEvent e) {
                if (!dragging) {
                    Square sq = pick(e.getPoint());
                    if (sq != null) for (SquareClickListener l : listeners) l.onSquareClicked(sq);
                }
                last = null;
            }

            @Override public void mouseMoved(MouseEvent e) {
                Square sq = pick(e.getPoint());
                if (sq == null ? hover != null : !sq.equals(hover)) { hover = sq; fastFrame(); }
            }

            @Override public void mouseExited(MouseEvent e) { hover = null; repaint(); }

            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                distance = Math.max(8, Math.min(26, distance * (1 + 0.08 * e.getPreciseWheelRotation())));
                fastFrame();
            }
        };
        addMouseListener(m);
        addMouseMotionListener(m);
        addMouseWheelListener(m);
    }

    /** Busca la cara dibujada más arriba bajo el cursor (las últimas tapan a las primeras). */
    private Square pick(Point p) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (h.shape.contains(p)) return h.squareIndex < 0 ? null : Square.fromIndex(h.squareIndex);
        }
        return null;
    }

    // ------------------------------------------------------------------ Util

    private static Color blend(Color a, Color b, double t) {
        return new Color(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    private static int clamp(double v) { return (int) Math.max(0, Math.min(255, v)); }
}
