package pathfinding.experiment;

import pathfinding.model.Grid;

import java.util.Random;

/** Builds reproducible random grids (same seed = same grid). */
public final class GridGenerator {
    private GridGenerator() { }

    /** @param density fraction of cells that become walls, e.g. 0.25 */
    public static Grid random(int rows, int cols, double density, long seed) {
        if (density < 0 || density >= 1) {
            throw new IllegalArgumentException("density must be in [0, 1)");
        }
        Random random = new Random(seed);
        Grid grid = new Grid(rows, cols);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (random.nextDouble() < density) {
                    grid.setBlocked(r, c, true);
                }
            }
        }
        return grid;
    }
}
