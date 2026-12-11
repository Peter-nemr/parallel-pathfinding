package pathfinding;

import org.junit.jupiter.api.Test;
import pathfinding.algorithm.BFSPathFinder;
import pathfinding.algorithm.DijkstraPathFinder;
import pathfinding.algorithm.PathFinder;
import pathfinding.experiment.GridGenerator;
import pathfinding.model.Cell;
import pathfinding.model.Grid;
import pathfinding.model.MovementRule;
import pathfinding.model.Path;
import pathfinding.model.PathRequest;
import pathfinding.util.PathValidator;

import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DijkstraPathFinderTest {
    private final PathFinder dijkstra = new DijkstraPathFinder();

    @Test
    void unreachableGoalGivesEmptyPath() {
        Grid grid = new Grid(3, 3);
        for (int r = 0; r < 3; r++) grid.setBlocked(r, 1, true);
        for (MovementRule rule : MovementRule.values()) {
            Path path = dijkstra.findPath(new PathRequest(grid, new Cell(0, 0), new Cell(0, 2), rule));
            assertFalse(path.exists(), "rule " + rule);
            assertEquals(0.0, path.totalCost());
        }
    }

    @Test
    void goalSurroundedByObstaclesIsUnreachable() {
        Grid grid = new Grid(5, 5);
        for (int r = 1; r <= 3; r++) for (int c = 1; c <= 3; c++) if (r != 2 || c != 2) grid.setBlocked(r, c, true);
        assertFalse(dijkstra.findPath(new PathRequest(grid, new Cell(0, 0), new Cell(2, 2),
                MovementRule.EIGHT_DIRECTIONS)).exists());
    }

    @Test
    void startEqualsGoalCostsNothing() {
        Path path = dijkstra.findPath(new PathRequest(new Grid(3, 3), new Cell(1, 1), new Cell(1, 1)));
        assertEquals(1, path.length());
        assertEquals(0.0, path.totalCost(), 1e-9);
    }

    @Test
    void blockedOrOutOfBoundsEndpointsGiveEmptyPath() {
        Grid grid = new Grid(3, 3);
        grid.setBlocked(2, 2, true);
        assertFalse(dijkstra.findPath(new PathRequest(grid, new Cell(0, 0), new Cell(2, 2))).exists());
        assertFalse(dijkstra.findPath(new PathRequest(grid, new Cell(2, 2), new Cell(0, 0))).exists());
        assertFalse(dijkstra.findPath(new PathRequest(grid, new Cell(0, 0), new Cell(9, 9))).exists());
        assertFalse(dijkstra.findPath(new PathRequest(grid, new Cell(-1, 0), new Cell(0, 0))).exists());
    }

    @Test
    void reconstructedPathIsValidAndItsCostMatchesTheCellCosts() {
        Random random = new Random(11);
        for (int trial = 0; trial < 30; trial++) {
            Grid grid = GridGenerator.randomWeighted(12, 12, 0.25, 9, 100 + trial);
            for (MovementRule rule : MovementRule.values()) {
                Cell start = randomWalkable(grid, random);
                Cell goal = randomWalkable(grid, random);
                PathRequest request = new PathRequest(grid, start, goal, rule);
                Path path = dijkstra.findPath(request);
                if (!path.exists()) continue;
                assertTrue(PathValidator.isValid(request, path));
                assertEquals(grid.weightedCostOf(path.getCells()), path.totalCost(), 1e-6);
            }
        }
    }

    @Test
    void costIsOptimalComparedWithBruteForceRelaxation() {
        Random random = new Random(5);
        for (int trial = 0; trial < 30; trial++) {
            Grid grid = GridGenerator.randomWeighted(8, 8, 0.2, 9, 500 + trial);
            for (MovementRule rule : MovementRule.values()) {
                Cell start = randomWalkable(grid, random);
                Cell goal = randomWalkable(grid, random);
                Path path = dijkstra.findPath(new PathRequest(grid, start, goal, rule));
                double expected = bellmanFord(grid, start, goal, rule);
                if (Double.isInfinite(expected)) assertFalse(path.exists());
                else assertEquals(expected, path.totalCost(), 1e-6);
            }
        }
    }

    @Test
    void onUnweightedGridDijkstraAndBfsAgreeOnNumberOfSteps() {
        Grid grid = GridGenerator.random(30, 30, 0.25, 3);
        Random random = new Random(1);
        for (int i = 0; i < 50; i++) {
            PathRequest request = new PathRequest(grid, randomWalkable(grid, random), randomWalkable(grid, random));
            assertEquals(new BFSPathFinder().findPath(request).length(), dijkstra.findPath(request).length());
        }
    }

    private static Cell randomWalkable(Grid grid, Random random) {
        while (true) {
            int r = random.nextInt(grid.getRows()), c = random.nextInt(grid.getCols());
            if (grid.isWalkable(r, c)) return new Cell(r, c);
        }
    }

    /** Independent reference implementation: relax every edge until nothing improves. */
    private static double bellmanFord(Grid grid, Cell start, Cell goal, MovementRule rule) {
        double[][] dist = new double[grid.getRows()][grid.getCols()];
        for (double[] row : dist) Arrays.fill(row, Double.POSITIVE_INFINITY);
        dist[start.row()][start.col()] = 0;
        boolean changed = true;
        while (changed) {
            changed = false;
            for (int r = 0; r < grid.getRows(); r++) {
                for (int c = 0; c < grid.getCols(); c++) {
                    if (Double.isInfinite(dist[r][c])) continue;
                    Cell from = new Cell(r, c);
                    for (Cell to : grid.neighbors(from, rule)) {
                        double candidate = dist[r][c] + grid.moveCost(from, to);
                        if (candidate + 1e-12 < dist[to.row()][to.col()]) {
                            dist[to.row()][to.col()] = candidate;
                            changed = true;
                        }
                    }
                }
            }
        }
        return dist[goal.row()][goal.col()];
    }
}
