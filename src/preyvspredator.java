import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Queue;
import java.util.Random;

class preyVspredator extends JPanel implements ActionListener {

    private static final int ROWS = 10;
    private static final int COLS = 10;
    private static final int CELL_SIZE = 60;

    private int deerRow;
    private int deerCol;

    private int wolfRow;
    private int wolfCol;

    private final int safeRow = 9;
    private final int safeCol = 0;

    private int foodRow;
    private int foodCol;

    private int score;
    private boolean gameOver;

    private final int[][] obstacles = {
            {3, 3}, {3, 4}, {3, 5},
            {6, 2}, {6, 3}, {6, 4}
    };

    private final Random random = new Random();
    private final Timer timer;

    public preyVspredator() {
        setPreferredSize(new Dimension(COLS * CELL_SIZE, ROWS * CELL_SIZE));
        setBackground(Color.WHITE);

        timer = new Timer(600, this);

        setupKeyBindings();
        resetGame();

        timer.start();
    }

    private void setupKeyBindings() {
        bindMove(KeyEvent.VK_W, "upW", -1, 0);
        bindMove(KeyEvent.VK_S, "downS", 1, 0);
        bindMove(KeyEvent.VK_A, "leftA", 0, -1);
        bindMove(KeyEvent.VK_D, "rightD", 0, 1);

        bindMove(KeyEvent.VK_UP, "upArrow", -1, 0);
        bindMove(KeyEvent.VK_DOWN, "downArrow", 1, 0);
        bindMove(KeyEvent.VK_LEFT, "leftArrow", 0, -1);
        bindMove(KeyEvent.VK_RIGHT, "rightArrow", 0, 1);

        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_R, 0), "restart"
        );

        getActionMap().put("restart", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                resetGame();
                timer.restart();
            }
        });
    }

    private void bindMove(int key, String name, int dr, int dc) {
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(key, 0), name
        );

        getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                moveDeer(dr, dc);
            }
        });
    }

    private void resetGame() {
        deerRow = 1;
        deerCol = 1;

        wolfRow = 8;
        wolfCol = 8;

        score = 0;
        gameOver = false;

        spawnFood();

        repaint();
    }

    private void moveDeer(int dr, int dc) {
        if (gameOver) {
            return;
        }

        int newRow = deerRow + dr;
        int newCol = deerCol + dc;

        if (inBounds(newRow, newCol) && !isBlocked(newRow, newCol)) {
            deerRow = newRow;
            deerCol = newCol;

            if (deerRow == foodRow && deerCol == foodCol) {
                score += 10;
                spawnFood();
            }

            checkGameEnd();
            repaint();
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (gameOver) {
            return;
        }

        Point next = nextMoveBfs(wolfRow, wolfCol, deerRow, deerCol);

        if (next != null) {
            wolfRow = next.x;
            wolfCol = next.y;
        }

        checkGameEnd();
        repaint();
    }

    private void checkGameEnd() {
        if (wolfRow == deerRow && wolfCol == deerCol) {
            endGame("Game Over! Wolf caught the deer.");
        } else if (deerRow == safeRow && deerCol == safeCol) {
            endGame("Congratulations! Deer reached the safe zone.");
        }
    }

    private void endGame(String message) {
        if (gameOver) {
            return;
        }

        gameOver = true;
        timer.stop();

        JOptionPane.showMessageDialog(this, message + "\nScore: " + score);
    }

    private void spawnFood() {
        do {
            foodRow = random.nextInt(ROWS);
            foodCol = random.nextInt(COLS);
        } while (
                isBlocked(foodRow, foodCol)
                        || foodRow == deerRow && foodCol == deerCol
                        || foodRow == wolfRow && foodCol == wolfCol
                        || foodRow == safeRow && foodCol == safeCol
        );
    }

    private boolean inBounds(int row, int col) {
        return row >= 0 && col >= 0 && row < ROWS && col < COLS;
    }

    private boolean isBlocked(int row, int col) {
        for (int[] obstacle : obstacles) {
            if (obstacle[0] == row && obstacle[1] == col) {
                return true;
            }
        }
        return false;
    }

    private Point nextMoveBfs(int startRow, int startCol, int targetRow, int targetCol) {
        boolean[][] visited = new boolean[ROWS][COLS];
        Point[][] parent = new Point[ROWS][COLS];

        Queue<Point> queue = new ArrayDeque<>();

        queue.add(new Point(startRow, startCol));
        visited[startRow][startCol] = true;

        int[] dr = {-1, 1, 0, 0};
        int[] dc = {0, 0, -1, 1};

        while (!queue.isEmpty()) {
            Point current = queue.remove();

            if (current.x == targetRow && current.y == targetCol) {
                break;
            }

            for (int i = 0; i < 4; i++) {
                int newRow = current.x + dr[i];
                int newCol = current.y + dc[i];

                if (
                        inBounds(newRow, newCol)
                                && !visited[newRow][newCol]
                                && !isBlocked(newRow, newCol)
                ) {
                    visited[newRow][newCol] = true;
                    parent[newRow][newCol] = current;
                    queue.add(new Point(newRow, newCol));
                }
            }
        }

        if (!visited[targetRow][targetCol]) {
            return null;
        }

        ArrayList<Point> path = new ArrayList<>();

        Point current = new Point(targetRow, targetCol);

        while (current != null) {
            path.add(current);
            current = parent[current.x][current.y];
        }

        Collections.reverse(path);

        if (path.size() > 1) {
            return path.get(1);
        }

        return path.get(0);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                g2.setColor(Color.WHITE);
                g2.fillRect(c * CELL_SIZE, r * CELL_SIZE, CELL_SIZE, CELL_SIZE);

                g2.setColor(Color.LIGHT_GRAY);
                g2.drawRect(c * CELL_SIZE, r * CELL_SIZE, CELL_SIZE, CELL_SIZE);
            }
        }

        g2.setColor(new Color(120, 220, 120));
        g2.fillRect(
                safeCol * CELL_SIZE + 4,
                safeRow * CELL_SIZE + 4,
                CELL_SIZE - 8,
                CELL_SIZE - 8
        );

        g2.setColor(Color.BLACK);
        g2.drawString(
                "SAFE",
                safeCol * CELL_SIZE + 13,
                safeRow * CELL_SIZE + 34
        );


        g2.setColor(Color.DARK_GRAY);
        for (int[] obstacle : obstacles) {
            g2.fillRect(
                    obstacle[1] * CELL_SIZE,
                    obstacle[0] * CELL_SIZE,
                    CELL_SIZE,
                    CELL_SIZE
            );
        }


        g2.setColor(Color.ORANGE);
        g2.fillOval(
                foodCol * CELL_SIZE + 18,
                foodRow * CELL_SIZE + 18,
                24,
                24
        );


        g2.setColor(Color.BLUE);
        g2.fillOval(
                deerCol * CELL_SIZE + 8,
                deerRow * CELL_SIZE + 8,
                44,
                44
        );

        g2.setColor(Color.WHITE);
        g2.drawString(
                "D",
                deerCol * CELL_SIZE + 26,
                deerRow * CELL_SIZE + 35
        );

        g2.setColor(Color.RED);
        g2.fillOval(
                wolfCol * CELL_SIZE + 8,
                wolfRow * CELL_SIZE + 8,
                44,
                44
        );

        g2.setColor(Color.WHITE);
        g2.drawString(
                "W",
                wolfCol * CELL_SIZE + 23,
                wolfRow * CELL_SIZE + 35
        );


        g2.setColor(new Color(255, 255, 255, 230));
        g2.fillRect(5, 5, 210, 28);

        g2.setColor(Color.BLACK);
        g2.drawRect(5, 5, 210, 28);
        g2.drawString("Score: " + score + "    R = Restart", 12, 24);

        g2.dispose();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Prey vs Predator Simulation");

            preyVspredator game = new preyVspredator();

            frame.add(game);
            frame.pack();

            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}