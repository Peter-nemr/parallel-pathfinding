package pathfinding;

import org.junit.jupiter.api.Test;
import pathfinding.algorithm.BFSPathFinder;
import pathfinding.algorithm.PathFinder;
import pathfinding.model.Cell;
import pathfinding.model.Grid;
import pathfinding.model.Path;
import pathfinding.model.PathRequest;
import pathfinding.util.PathValidator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BFSPathFinderTest {
    private final PathFinder finder = new BFSPathFinder();

    @Test
    void straightLineOnEmptyGrid() {
        Grid grid = new Grid(1, 5);
        PathRequest request = new PathRequest(grid, new Cell(0, 0), new Cell(0, 4));
        Path path = finder.findPath(request);
        assertEquals(5, path.length());
        assertTrue(PathValidator.isValid(request, path));
    }

    @Test
    void goesAroundWall() {
        Grid grid = new Grid(3, 3);
        grid.setBlocked(1, 1, true);
        PathRequest request = new PathRequest(grid, new Cell(0, 0), new Cell(2, 2));
        Path path = finder.findPath(request);
        assertEquals(5, path.length());          // 4 steps = Manhattan distance, wall does not hurt
        assertTrue(PathValidator.isValid(request, path));
    }

    @Test
    void detoursThroughGap() {
        Grid grid = new Grid(3, 3);
        grid.setBlocked(0, 1, true);
        grid.setBlocked(1, 1, true);             // wall with a gap at the bottom
        PathRequest request = new PathRequest(grid, new Cell(0, 0), new Cell(0, 2));
        Path path = finder.findPath(request);
        assertEquals(7, path.length());          // down, down, right, right, up, up = 6 steps
        assertTrue(PathValidator.isValid(request, path));
    }

    @Test
    void unreachableGoalGivesEmptyPath() {
        Grid grid = new Grid(3, 3);
        for (int r = 0; r < 3; r++) grid.setBlocked(r, 1, true);   // full wall
        Path path = finder.findPath(new PathRequest(grid, new Cell(0, 0), new Cell(0, 2)));
        assertFalse(path.exists());
    }

    @Test
    void startEqualsGoal() {
        Grid grid = new Grid(3, 3);
        Path path = finder.findPath(new PathRequest(grid, new Cell(1, 1), new Cell(1, 1)));
        assertEquals(1, path.length());
    }

    @Test
    void blockedStartOrGoalGivesEmptyPath() {
        Grid grid = new Grid(3, 3);
        grid.setBlocked(2, 2, true);
        assertFalse(finder.findPath(new PathRequest(grid, new Cell(0, 0), new Cell(2, 2))).exists());
        assertFalse(finder.findPath(new PathRequest(grid, new Cell(2, 2), new Cell(0, 0))).exists());
    }

    @Test
    void outOfBoundsGivesEmptyPath() {
        Grid grid = new Grid(3, 3);
        assertFalse(finder.findPath(new PathRequest(grid, new Cell(0, 0), new Cell(5, 5))).exists());
    }

    @Test
    void eightDirectionPathUsesDiagonalsAndIsValid() {
        Grid grid = new Grid(4, 4);
        PathRequest request = new PathRequest(grid, new Cell(0, 0), new Cell(3, 3), pathfinding.model.MovementRule.EIGHT_DIRECTIONS);
        Path path = finder.findPath(request);
        assertEquals(4, path.length());           // 3 diagonal steps
        assertTrue(PathValidator.isValid(request, path));
    }

    @Test
    void reconstructedPathStartsAtStartEndsAtGoalWithoutRepeats() {
        Grid grid = new Grid(6, 6);
        grid.setBlocked(2, 2, true); grid.setBlocked(3, 2, true); grid.setBlocked(2, 3, true);
        PathRequest request = new PathRequest(grid, new Cell(0, 0), new Cell(5, 5));
        Path path = finder.findPath(request);
        assertEquals(new Cell(0, 0), path.getCells().get(0));
        assertEquals(new Cell(5, 5), path.getCells().get(path.length() - 1));
        assertEquals(path.length(), path.getCells().stream().distinct().count());
        assertTrue(PathValidator.isValid(request, path));
    }
}
