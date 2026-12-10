package pathfinding.gui;

import pathfinding.algorithm.*;
import pathfinding.experiment.GridGenerator;
import pathfinding.model.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.Random;

/**
 * Interactive visualizer for BFS and Dijkstra. Every cell has a hidden cost (1-9) that can be
 * shown with a button. Only Dijkstra uses the costs; BFS ignores them.
 */
public class PathfindingGui extends JPanel {
    private static final int CELL_SIZE = 30;
    private static final int MIN_COST = 1;
    private static final int MAX_COST = 9;
    private final JLabel status = new JLabel(" ");
    private final int rows, cols;
    private Grid grid;
    private Cell start, goal;
    private Path path = Path.empty();
    private String algorithm = "Dijkstra";
    private MovementRule movementRule = MovementRule.FOUR_DIRECTIONS;
    private boolean showCosts = false; // toggled by the "Show costs" button

    public PathfindingGui(int rows, int cols) {
        this.rows = rows;
        this.cols = cols;
        grid = new Grid(rows, cols);
        start = new Cell(0, 0);
        goal = new Cell(rows - 1, cols - 1);
        randomizeCellCosts();
        setPreferredSize(new Dimension(cols * CELL_SIZE, rows * CELL_SIZE));
        setBackground(Color.WHITE);
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { handleClick(e); }
        });
        recompute();
    }

    /** Give every cell an independent integer entry cost from 1 through 9. */
    private void randomizeCellCosts() {
        Random random = new Random();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                grid.setTerrainCost(r, c, MIN_COST + random.nextInt(MAX_COST - MIN_COST + 1));
            }
        }
    }

    private void handleClick(MouseEvent e) {
        Cell cell = new Cell(e.getY() / CELL_SIZE, e.getX() / CELL_SIZE);
        if (!grid.inBounds(cell)) return;
        int r = cell.row(), c = cell.col();
        if (e.isShiftDown()) {
            start = cell;
            grid.setBlocked(r, c, false);
        } else if (e.isControlDown()) {
            goal = cell;
            grid.setBlocked(r, c, false);
        } else if (e.isAltDown()) {
            // Alt-click assigns a new random cost to this cell.
            grid.setTerrainCost(r, c, MIN_COST + new Random().nextInt(MAX_COST - MIN_COST + 1));
        } else if (!cell.equals(start) && !cell.equals(goal)) {
            grid.setBlocked(r, c, !grid.isBlocked(r, c));
        }
        recompute();
    }

    private PathFinder selectedFinder() {
        return switch (algorithm) {
            case "BFS" -> new BFSPathFinder();
            default -> new DijkstraPathFinder();
        };
    }

    private void recompute() {
        long begin = System.nanoTime();
        path = selectedFinder().findPath(new PathRequest(grid, start, goal, movementRule));
        double ms = (System.nanoTime() - begin) / 1_000_000.0;
        if (!path.exists()) {
            status.setText("  No path exists | " + algorithm);
        } else if (algorithm.equals("Dijkstra")) {
            status.setText(String.format("  Dijkstra | uses cell costs | %d steps | minimum total cost %.2f | %.3f ms",
                    path.length() - 1, path.totalCost(), ms));
        } else {
            status.setText(String.format("  BFS | fewest steps, ignores cell costs | %d steps"
                            + " | cell costs on this route %.2f | %.3f ms",
                    path.length() - 1, grid.weightedCostOf(path.getCells()), ms));
        }
        repaint();
    }

    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        // Draw the cell backgrounds. More expensive cells are darker orange.
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid.isBlocked(r, c)) {
                    g.setColor(new Color(55, 60, 68));
                } else {
                    int cost = (int) Math.round(grid.getTerrainCost(r, c));
                    int shade = 35 + cost * 17;
                    boolean tinted = showCosts && cost != 1;
                    g.setColor(tinted ? new Color(255, Math.max(95, 235 - shade), 110) : Color.WHITE);
                }
                g.fillRect(c * CELL_SIZE, r * CELL_SIZE, CELL_SIZE, CELL_SIZE);
            }
        }

        // Highlight the chosen route.
        g.setColor(new Color(100, 170, 255));
        for (Cell cell : path.getCells()) {
            if (!cell.equals(start) && !cell.equals(goal)) {
                g.fillRect(cell.col() * CELL_SIZE + 1, cell.row() * CELL_SIZE + 1,
                        CELL_SIZE - 1, CELL_SIZE - 1);
            }
        }
        paintCell(g, start, new Color(40, 180, 70));
        paintCell(g, goal, new Color(220, 50, 50));

        // Display the numeric cost in every cell, but only while "Show costs" is switched on.
        g.setFont(getFont().deriveFont(Font.BOLD, 12f));
        FontMetrics fm = g.getFontMetrics();
        for (int r = 0; showCosts && r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                g.setColor(grid.isBlocked(r, c) ? Color.WHITE : Color.BLACK);
                String value = String.valueOf((int) Math.round(grid.getTerrainCost(r, c)));
                int x = c * CELL_SIZE + (CELL_SIZE - fm.stringWidth(value)) / 2;
                int y = r * CELL_SIZE + (CELL_SIZE - fm.getHeight()) / 2 + fm.getAscent();
                g.drawString(value, x, y);
            }
        }

        g.setColor(new Color(205, 210, 216));
        for (int r = 0; r <= rows; r++) g.drawLine(0, r * CELL_SIZE, cols * CELL_SIZE, r * CELL_SIZE);
        for (int c = 0; c <= cols; c++) g.drawLine(c * CELL_SIZE, 0, c * CELL_SIZE, rows * CELL_SIZE);
    }

    private void paintCell(Graphics g, Cell cell, Color color) {
        g.setColor(color);
        g.fillRect(cell.col() * CELL_SIZE + 1, cell.row() * CELL_SIZE + 1, CELL_SIZE - 1, CELL_SIZE - 1);
    }

    public static void launch(int rows, int cols) {
        SwingUtilities.invokeLater(() -> {
            PathfindingGui panel = new PathfindingGui(rows, cols);
            JComboBox<String> algorithms = new JComboBox<>(new String[]{"BFS", "Dijkstra"});
            algorithms.setSelectedItem("Dijkstra");
            JComboBox<MovementRule> movement = new JComboBox<>(MovementRule.values());
            JToggleButton showCosts = new JToggleButton("Show costs");
            showCosts.setToolTipText("Show / hide the cost number on every cell (only Dijkstra uses the costs)");
            showCosts.addActionListener(e -> {
                panel.showCosts = showCosts.isSelected();
                showCosts.setText(panel.showCosts ? "Hide costs" : "Show costs");
                panel.repaint();
            });
            JButton randomWalls = new JButton("Random walls");
            randomWalls.addActionListener(e -> {
                panel.grid = GridGenerator.random(rows, cols, 0.25, System.nanoTime());
                panel.randomizeCellCosts();
                panel.keepEndpointsOpen();
                panel.recompute();
            });
            JButton randomCosts = new JButton("Random cell costs (1-9)");
            randomCosts.addActionListener(e -> {
                panel.randomizeCellCosts();
                panel.recompute();
            });
            JButton clear = new JButton("Clear walls / reset costs");
            clear.addActionListener(e -> {
                panel.grid.clear();
                panel.randomizeCellCosts();
                panel.recompute();
            });
            algorithms.addActionListener(e -> {
                panel.algorithm = (String) algorithms.getSelectedItem();
                panel.recompute();
            });
            movement.addActionListener(e -> {
                panel.movementRule = (MovementRule) movement.getSelectedItem();
                panel.recompute();
            });

            JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
            controls.add(new JLabel("Algorithm:")); controls.add(algorithms);
            controls.add(new JLabel("Movement:")); controls.add(movement);
            controls.add(showCosts); controls.add(randomWalls); controls.add(randomCosts); controls.add(clear);

            JPanel bottom = new JPanel(new BorderLayout());
            bottom.add(panel.status, BorderLayout.CENTER);
            JLabel help = new JLabel("  Click: wall | Alt+click: randomize this cell cost | Shift+click: START | Ctrl+click: GOAL | Only Dijkstra uses cell costs");
            JPanel south = new JPanel(new BorderLayout());
            south.add(help, BorderLayout.NORTH); south.add(bottom, BorderLayout.SOUTH);
            JFrame frame = new JFrame("Weighted Pathfinding Visualizer");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.add(controls, BorderLayout.NORTH);
            frame.add(panel, BorderLayout.CENTER);
            frame.add(south, BorderLayout.SOUTH);
            frame.pack(); frame.setLocationRelativeTo(null); frame.setVisible(true);
        });
    }

    private void keepEndpointsOpen() {
        grid.setBlocked(start.row(), start.col(), false);
        grid.setBlocked(goal.row(), goal.col(), false);
    }
}
