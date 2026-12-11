package pathfinding;

import org.junit.jupiter.api.Test;
import pathfinding.algorithm.BFSPathFinder;
import pathfinding.algorithm.DijkstraPathFinder;
import pathfinding.algorithm.PathFinders;
import pathfinding.model.Cell;
import pathfinding.model.Grid;
import pathfinding.model.PathRequest;
import pathfinding.util.GridValidator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GridValidatorTest {

    @Test
    void normalGridIsValid() {
        assertTrue(GridValidator.isValid(new Grid(4, 4)));
        GridValidator.requireValid(new Grid(4, 4));
    }

    @Test
    void gridWithOnlyObstaclesIsRejected() {
        Grid grid = new Grid(2, 2);
        for (int r = 0; r < 2; r++) for (int c = 0; c < 2; c++) grid.setBlocked(r, c, true);
        assertFalse(GridValidator.isValid(grid));
        assertThrows(IllegalArgumentException.class, () -> GridValidator.requireValid(grid));
    }

    @Test
    void nullGridIsRejected() {
        assertFalse(GridValidator.isValid(null));
    }

    @Test
    void gridConstructorRejectsBadSizes() {
        assertThrows(IllegalArgumentException.class, () -> new Grid(0, 5));
        assertThrows(IllegalArgumentException.class, () -> new Grid(5, -1));
    }

    @Test
    void invalidCellCostsCannotBeStored() {
        Grid grid = new Grid(2, 2);
        assertThrows(IllegalArgumentException.class, () -> grid.setTerrainCost(0, 0, 0.5));
        assertThrows(IllegalArgumentException.class, () -> grid.setTerrainCost(0, 0, Double.NaN));
        assertThrows(IndexOutOfBoundsException.class, () -> grid.setBlocked(5, 5, true));
    }

    @Test
    void endpointChecksDetectObstaclesAndOutOfBounds() {
        Grid grid = new Grid(3, 3);
        grid.setBlocked(1, 1, true);
        assertNull(GridValidator.endpointProblem(new PathRequest(grid, new Cell(0, 0), new Cell(2, 2))));
        assertNotNull(GridValidator.endpointProblem(new PathRequest(grid, new Cell(1, 1), new Cell(2, 2))));
        assertNotNull(GridValidator.endpointProblem(new PathRequest(grid, new Cell(0, 0), new Cell(1, 1))));
        assertNotNull(GridValidator.endpointProblem(new PathRequest(grid, new Cell(0, 0), new Cell(3, 0))));
        assertFalse(GridValidator.hasUsableEndpoints(new PathRequest(grid, new Cell(-1, 0), new Cell(0, 0))));
    }

    @Test
    void pathRequestRejectsNulls() {
        assertThrows(IllegalArgumentException.class, () -> new PathRequest(null, new Cell(0, 0), new Cell(0, 0)));
        assertThrows(IllegalArgumentException.class, () -> new PathRequest(new Grid(2, 2), null, new Cell(0, 0)));
    }

    @Test
    void selectorUsesBfsForUnweightedAndDijkstraForWeightedGrids() {
        Grid grid = new Grid(3, 3);
        assertInstanceOf(BFSPathFinder.class, PathFinders.forGrid(grid));
        grid.setTerrainCost(1, 1, 5);
        assertInstanceOf(DijkstraPathFinder.class, PathFinders.forGrid(grid));
        assertEquals(true, grid.hasWeights());
    }
}
