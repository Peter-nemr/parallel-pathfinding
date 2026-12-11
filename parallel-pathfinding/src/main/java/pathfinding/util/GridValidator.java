package pathfinding.util;

import pathfinding.model.Grid;
import pathfinding.model.PathRequest;

import java.util.ArrayList;
import java.util.List;

/**
 * Validates grids (size, obstacle map, cell costs) and the endpoints of a request
 * (inside the grid and not on an obstacle) before any search is run.
 */
public final class GridValidator {
    private GridValidator() { }

    /** Returns a list of problems found in the grid; an empty list means the grid is valid. */
    public static List<String> problems(Grid grid) {
        List<String> problems = new ArrayList<>();
        if (grid == null) {
            problems.add("grid is null");
            return problems;
        }
        if (grid.getRows() <= 0 || grid.getCols() <= 0) {
            problems.add("grid size must be positive");
            return problems;
        }
        if (grid.walkableCount() == 0) {
            problems.add("grid has no walkable cell (every cell is an obstacle)");
        }
        for (int r = 0; r < grid.getRows(); r++) {
            for (int c = 0; c < grid.getCols(); c++) {
                double cost = grid.getTerrainCost(r, c);
                if (!Double.isFinite(cost) || cost < 1.0) {
                    problems.add("invalid cost " + cost + " at (" + r + "," + c + ")");
                }
            }
        }
        return problems;
    }

    public static boolean isValid(Grid grid) {
        return problems(grid).isEmpty();
    }

    /** Throws IllegalArgumentException describing the first problem, if any. */
    public static void requireValid(Grid grid) {
        List<String> problems = problems(grid);
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException("Invalid grid: " + problems.get(0));
        }
    }

    /** Describes why the request cannot be searched, or returns null when start and goal are usable. */
    public static String endpointProblem(PathRequest request) {
        Grid grid = request.grid();
        if (!grid.inBounds(request.start())) return "start " + request.start() + " is outside the grid";
        if (!grid.inBounds(request.goal())) return "goal " + request.goal() + " is outside the grid";
        if (!grid.isWalkable(request.start())) return "start " + request.start() + " is an obstacle";
        if (!grid.isWalkable(request.goal())) return "goal " + request.goal() + " is an obstacle";
        return null;
    }

    /** True when both endpoints are inside the grid and not obstacles. */
    public static boolean hasUsableEndpoints(PathRequest request) {
        return endpointProblem(request) == null;
    }
}
