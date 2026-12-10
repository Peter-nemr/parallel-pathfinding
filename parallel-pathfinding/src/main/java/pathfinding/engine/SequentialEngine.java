package pathfinding.engine;

import pathfinding.algorithm.PathFinder;
import pathfinding.model.Path;
import pathfinding.model.PathRequest;

import java.util.ArrayList;
import java.util.List;

/** Baseline: solve the requests one after another on the calling thread. */
public class SequentialEngine implements RequestProcessor {
    private final PathFinder finder;

    public SequentialEngine(PathFinder finder) {
        this.finder = finder;
    }

    @Override
    public List<Path> processAll(List<PathRequest> requests) {
        List<Path> results = new ArrayList<>(requests.size());
        for (PathRequest request : requests) {
            results.add(finder.findPath(request));
        }
        return results;
    }

    @Override
    public String name() { return "sequential"; }
}
