package pathfinding.experiment;

import pathfinding.model.Cell;
import pathfinding.model.Grid;
import pathfinding.model.PathRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Creates random start/goal pairs on walkable cells (reproducible via seed). */
public final class RequestGenerator {
    private RequestGenerator() { }

    public static List<PathRequest> random(Grid grid, int count, long seed) {
        if (grid.walkableCount() == 0) {
            throw new IllegalArgumentException("Grid has no walkable cells");
        }
        Random random = new Random(seed);
        List<PathRequest> requests = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            requests.add(new PathRequest(grid, randomWalkable(grid, random), randomWalkable(grid, random)));
        }
        return requests;
    }

    private static Cell randomWalkable(Grid grid, Random random) {
        while (true) {
            int r = random.nextInt(grid.getRows());
            int c = random.nextInt(grid.getCols());
            if (grid.isWalkable(r, c)) {
                return new Cell(r, c);
            }
        }
    }
}
