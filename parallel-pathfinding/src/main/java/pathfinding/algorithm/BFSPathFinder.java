package pathfinding.algorithm;

import pathfinding.model.Cell;
import pathfinding.model.Grid;
import pathfinding.model.Path;
import pathfinding.model.PathRequest;
import pathfinding.util.GridValidator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Breadth-first search: finds the route with the fewest moves.
 * It ignores cell costs, so it is only optimal on unweighted grids
 * (use {@link DijkstraPathFinder} when cells have different costs).
 * All state is local to one call, so one instance can be shared by many threads.
 */
public class BFSPathFinder implements PathFinder {

    @Override
    public Path findPath(PathRequest request) {
        if (!GridValidator.hasUsableEndpoints(request)) {
            return Path.empty();
        }
        Grid grid = request.grid();
        int cols = grid.getCols();
        int startId = id(request.start(), cols);
        int goalId = id(request.goal(), cols);

        int[] parent = new int[grid.getRows() * cols];   // -1 = not visited yet
        Arrays.fill(parent, -1);
        int[] queue = new int[parent.length];
        int head = 0;
        int tail = 0;
        queue[tail++] = startId;
        parent[startId] = startId;

        while (head < tail) {
            int currentId = queue[head++];
            if (currentId == goalId) {
                return rebuild(parent, startId, goalId, cols, grid);
            }
            Cell current = new Cell(currentId / cols, currentId % cols);
            for (Cell next : grid.neighbors(current, request.movementRule())) {
                int nextId = id(next, cols);
                if (parent[nextId] == -1) {
                    parent[nextId] = currentId;
                    queue[tail++] = nextId;
                }
            }
        }
        return Path.empty();   // goal is unreachable
    }

    private static int id(Cell cell, int cols) {
        return cell.row() * cols + cell.col();
    }

    /** Walks the parent links from goal back to start, then reverses the list. */
    private static Path rebuild(int[] parent, int startId, int goalId, int cols, Grid grid) {
        List<Cell> cells = new ArrayList<>();
        int at = goalId;
        while (at != startId) {
            cells.add(new Cell(at / cols, at % cols));
            at = parent[at];
        }
        cells.add(new Cell(startId / cols, startId % cols));
        Collections.reverse(cells);

        double distance = 0;   // BFS reports geometric length (1 straight, sqrt(2) diagonal)
        for (int i = 1; i < cells.size(); i++) {
            distance += grid.stepDistance(cells.get(i - 1), cells.get(i));
        }
        return new Path(cells, distance);
    }
}
