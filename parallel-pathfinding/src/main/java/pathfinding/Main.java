 package pathfinding;

import pathfinding.algorithm.BFSPathFinder;
import pathfinding.experiment.PathfindingExperiment;
import pathfinding.gui.PathfindingGui;
import pathfinding.model.Cell;
import pathfinding.model.Grid;
import pathfinding.model.Path;
import pathfinding.model.PathRequest;

import java.util.HashSet;
import java.util.Set;

/**
 * Entry point.
 *   (no args) -> run the full benchmark and write data/results.csv
 *   demo      -> solve one small grid and print it as text
 *   gui       -> open the Swing visualizer (bonus)
 */
public class Main {
    public static void main(String[] args) {
        String mode = args.length > 0 ? args[0].toLowerCase() : "benchmark";
        switch (mode) {
            case "demo" -> demo();
            case "gui" -> PathfindingGui.launch(25, 40);
            default -> new PathfindingExperiment().runDefault();
        }
    }

    private static void demo() {
        Grid grid = new Grid(5, 7);
        for (int r = 0; r < 4; r++) grid.setBlocked(r, 3, true);   // a wall with a gap at the bottom
        Cell start = new Cell(0, 0);
        Cell goal = new Cell(0, 6);

        Path path = new BFSPathFinder().findPath(new PathRequest(grid, start, goal));
        System.out.println(path.exists() ? "Shortest path: " + (path.length() - 1) + " steps" : "No path");

        Set<Cell> onPath = new HashSet<>(path.getCells());
        for (int r = 0; r < grid.getRows(); r++) {
            StringBuilder line = new StringBuilder();
            for (int c = 0; c < grid.getCols(); c++) {
                Cell cell = new Cell(r, c);
                if (cell.equals(start)) line.append('S');
                else if (cell.equals(goal)) line.append('G');
                else if (grid.isBlocked(r, c)) line.append('#');
                else if (onPath.contains(cell)) line.append('*');
                else line.append('.');
                line.append(' ');
            }
            System.out.println(line);
        }
    }
}
