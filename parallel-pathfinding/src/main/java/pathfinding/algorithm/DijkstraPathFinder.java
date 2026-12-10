package pathfinding.algorithm;

import pathfinding.model.*;

/**
 * Dijkstra finds the route with the minimum accumulated cost. The cost of a step is the
 * destination cell's cost (1-9) multiplied by the step distance (1 straight, sqrt(2) diagonal).
 */
public class DijkstraPathFinder implements PathFinder {
    @Override public Path findPath(PathRequest request){ return SearchSupport.search(request); }
}
