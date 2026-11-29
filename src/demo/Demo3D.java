package demo;

import chess3d.Board3DService;
import chess3d.api.Board3DTheme;
import chess3d.api.PieceColor;
import chess3d.api.Square;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Demo del módulo chess3d. NO contiene reglas de ajedrez: solo muestra cómo
 * conectar los clics del tablero con tu propia lógica (aquí, mover sin validar).
 */
public class Demo3D {

    private static final String START = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR";

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Demo3D::start);
    }

    private static void start() {
        Board3DService board = new Board3DService();
        board.loadFen(START);

        JLabel status = new JLabel("Arrastra para girar · rueda para zoom · clic para seleccionar y mover");
        status.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        // Aquí iría tu lógica real: pedirle las jugadas legales y validar el movimiento.
        board.onSquareClicked(sq -> {
            Square sel = board.getSelected();
            if (sel == null) {
                if (board.pieceTypeAt(sq) != null) {
                    board.setSelected(sq);
                    board.setHighlights(neighbours(sq));     // ejemplo de resaltado
                    status.setText("Seleccionada " + board.pieceTypeAt(sq) + " en " + sq);
                }
            } else {
                if (!sq.equals(sel)) board.movePiece(sel, sq);
                board.setSelected(null);
                board.clearHighlights();
                status.setText(sq.equals(sel) ? "Selección cancelada" : "Movida " + sel + " → " + sq);
            }
        });

        JButton white = new JButton("Vista blancas");
        JButton black = new JButton("Vista negras");
        JButton theme = new JButton("Cambiar tema");
        JButton reset = new JButton("Reiniciar");
        white.addActionListener(e -> board.setViewFrom(PieceColor.WHITE));
        black.addActionListener(e -> board.setViewFrom(PieceColor.BLACK));
        boolean[] marble = {false};
        theme.addActionListener(e -> {
            marble[0] = !marble[0];
            board.setTheme(marble[0] ? Board3DTheme.marble() : Board3DTheme.classicWood());
        });
        reset.addActionListener(e -> { board.loadFen(START); board.resetCamera(); });

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        toolbar.add(white);
        toolbar.add(black);
        toolbar.add(theme);
        toolbar.add(reset);

        JFrame frame = new JFrame("Ajedrez 3D - Java Swing");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(toolbar, BorderLayout.NORTH);
        frame.add(board.getComponent(), BorderLayout.CENTER);
        frame.add(status, BorderLayout.SOUTH);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private static List<Square> neighbours(Square s) {
        List<Square> out = new ArrayList<>();
        for (int df = -1; df <= 1; df++)
            for (int dr = -1; dr <= 1; dr++) {
                int f = s.file() + df, r = s.rank() + dr;
                if ((df != 0 || dr != 0) && f >= 0 && f < 8 && r >= 0 && r < 8) out.add(new Square(f, r));
            }
        return out;
    }
}
