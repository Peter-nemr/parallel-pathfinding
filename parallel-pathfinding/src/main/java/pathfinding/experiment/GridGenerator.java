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

    /** Like {@link #random} but every cell also gets an integer entry cost in [1, maxCost]. */
    public static Grid randomWeighted(int rows, int cols, double density, int maxCost, long seed) {
        Grid grid = random(rows, cols, density, seed);
        Random random = new Random(seed ^ 0x9E3779B97F4A7C15L);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                grid.setTerrainCost(r, c, 1 + random.nextInt(maxCost));
            }
        }
        return grid;
    }
}
