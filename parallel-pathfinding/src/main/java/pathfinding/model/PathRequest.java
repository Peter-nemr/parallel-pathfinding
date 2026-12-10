package pathfinding.model;

/** One independent pathfinding job. The 3-argument constructor preserves old callers. */
public record PathRequest(Grid grid, Cell start, Cell goal, MovementRule movementRule) {
    public PathRequest(Grid grid, Cell start, Cell goal) {
        this(grid, start, goal, MovementRule.FOUR_DIRECTIONS);
    }

    public PathRequest {
        if (grid == null || start == null || goal == null || movementRule == null) {
            throw new IllegalArgumentException("Grid, endpoints and movement rule are required");
        }
    }
}
