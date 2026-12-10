package pathfinding.algorithm;

import pathfinding.model.Path;
import pathfinding.model.PathRequest;

/** Strategy interface: any shortest-path algorithm implements this. */
public interface PathFinder {
    /** Returns the shortest path, or Path.empty() if the goal is unreachable. */
    Path findPath(PathRequest request);
}
