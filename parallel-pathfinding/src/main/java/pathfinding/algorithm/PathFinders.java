package pathfinding.algorithm;

import pathfinding.model.Grid;

/** Chooses the right algorithm for a grid so BFS is never used where cell costs matter. */
public final class PathFinders {
    private PathFinders() { }

    /** BFS for unweighted grids (fewest moves), Dijkstra as soon as any cell costs more than 1. */
    public static PathFinder forGrid(Grid grid) {
        return grid.hasWeights() ? new DijkstraPathFinder() : new BFSPathFinder();
    }
}
