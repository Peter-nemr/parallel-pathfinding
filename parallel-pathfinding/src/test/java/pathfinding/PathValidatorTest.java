package pathfinding;

import org.junit.jupiter.api.Test;
import pathfinding.model.Cell;
import pathfinding.model.Grid;
import pathfinding.model.Path;
import pathfinding.model.PathRequest;
import pathfinding.util.PathValidator;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PathValidatorTest {
    private final Grid grid = new Grid(3, 3);
    private final PathRequest request = new PathRequest(grid, new Cell(0, 0), new Cell(0, 2));

    @Test
    void acceptsLegalPath() {
        Path path = new Path(List.of(new Cell(0, 0), new Cell(0, 1), new Cell(0, 2)));
        assertTrue(PathValidator.isValid(request, path));
    }

    @Test
    void rejectsJump() {
        Path path = new Path(List.of(new Cell(0, 0), new Cell(0, 2)));
        assertFalse(PathValidator.isValid(request, path));
    }

    @Test
    void rejectsDiagonalStep() {
        Path path = new Path(List.of(new Cell(0, 0), new Cell(1, 1), new Cell(0, 2)));
        assertFalse(PathValidator.isValid(request, path));
    }

    @Test
    void rejectsPathThroughWall() {
        grid.setBlocked(0, 1, true);
        Path path = new Path(List.of(new Cell(0, 0), new Cell(0, 1), new Cell(0, 2)));
        assertFalse(PathValidator.isValid(request, path));
    }

    @Test
    void rejectsWrongEndpoints() {
        Path path = new Path(List.of(new Cell(0, 1), new Cell(0, 2)));
        assertFalse(PathValidator.isValid(request, path));
    }

    @Test
    void rejectsEmptyPath() {
        assertFalse(PathValidator.isValid(request, Path.empty()));
    }
}
