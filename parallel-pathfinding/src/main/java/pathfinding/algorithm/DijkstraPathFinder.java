package pathfinding.algorithm;

import pathfinding.model.Cell;
import pathfinding.model.Grid;
import pathfinding.model.Path;
import pathfinding.model.PathRequest;
import pathfinding.util.GridValidator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Dijkstra's algorithm: finds the route with the minimum accumulated cost.
 * The cost of one step is the destination cell's cost (1-9) multiplied by the step
 * distance (1 straight, sqrt(2) diagonal). All costs are positive, so the first time
 * the goal is taken from the priority queue its route is optimal.
 * All state is local to one call, so one instance can be shared by many threads.
 */
public class DijkstraPathFinder implements PathFinder {
    private static final double EPSILON = 1e-10;

    /** A queue entry: a cell and the cost of the route that reached it. */
    private record Entry(int id, double cost) { }

    @Override
    public Path findPath(PathRequest request) {
        if (!GridValidator.hasUsableEndpoints(request)) {
            return Path.empty();
        }
        Grid grid = request.grid();
        int cols = grid.getCols();
        int size = grid.getRows() * cols;
        int startId = request.start().row() * cols + request.start().col();
        int goalId = request.goal().row() * cols + request.goal().col();

        double[] best = new double[size];       // cheapest known cost to reach each cell
        Arrays.fill(best, Double.POSITIVE_INFINITY);
        int[] parent = new int[size];           // previous cell on the cheapest known route
        Arrays.fill(parent, -1);

        PriorityQueue<Entry> open = new PriorityQueue<>(Comparator.comparingDouble(Entry::cost));
        best[startId] = 0;
        parent[startId] = startId;
        open.add(new Entry(startId, 0));

        while (!open.isEmpty()) {
            Entry entry = open.poll();
            int currentId = entry.id();
            if (entry.cost() > best[currentId] + EPSILON) {
                continue;                        // stale entry: a cheaper route was found later
            }
            if (currentId == goalId) {
                return rebuild(parent, startId, goalId, cols, best[goalId]);
            }
            Cell current = new Cell(currentId / cols, currentId % cols);
            for (Cell next : grid.neighbors(current, request.movementRule())) {
                int nextId = next.row() * cols + next.col();
                double candidate = best[currentId] + grid.moveCost(current, next);
                if (candidate + EPSILON < best[nextId]) {
                    best[nextId] = candidate;
                    parent[nextId] = currentId;
                    open.add(new Entry(nextId, candidate));
                }
            }
        }
        return Path.empty();   // goal is unreachable
    }

    /** Walks the parent links from goal back to start, then reverses the list. */
    private static Path rebuild(int[] parent, int startId, int goalId, int cols, double totalCost) {
        List<Cell> cells = new ArrayList<>();
        int at = goalId;
        while (at != startId) {
            if (at < 0 || parent[at] < 0) {
                return Path.empty();             // broken chain: should never happen
            }
            cells.add(new Cell(at / cols, at % cols));
            at = parent[at];
        }
        cells.add(new Cell(startId / cols, startId % cols));
        Collections.reverse(cells);
        return new Path(cells, totalCost);
    }
}
