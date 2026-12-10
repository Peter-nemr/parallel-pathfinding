package pathfinding.engine;

import pathfinding.model.Path;
import pathfinding.model.PathRequest;

import java.util.List;

/** Handles a whole batch of requests; results come back in the same order as the requests. */
public interface RequestProcessor {
    List<Path> processAll(List<PathRequest> requests);

    String name();
}
