package pathfinding;

import org.junit.jupiter.api.Test;
import pathfinding.algorithm.BFSPathFinder;
import pathfinding.engine.ParallelPathfindingEngine;
import pathfinding.engine.SequentialEngine;
import pathfinding.experiment.GridGenerator;
import pathfinding.experiment.RequestGenerator;
import pathfinding.model.Grid;
import pathfinding.model.Path;
import pathfinding.model.PathRequest;
import pathfinding.util.PathValidator;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParallelVsSequentialTest {

    @Test
    void parallelMatchesSequentialForAllThreadCounts() {
        BFSPathFinder finder = new BFSPathFinder();
        Grid grid = GridGenerator.random(100, 100, 0.30, 7L);
        List<PathRequest> requests = RequestGenerator.random(grid, 200, 99L);

        List<Path> expected = new SequentialEngine(finder).processAll(requests);

        for (int threads : new int[]{1, 2, 4, 8}) {
            try (ParallelPathfindingEngine engine = new ParallelPathfindingEngine(finder, threads)) {
                List<Path> actual = engine.processAll(requests);
                assertEquals(expected, actual, "mismatch with " + threads + " threads");
            }
        }
    }

    @Test
    void everyFoundPathIsValid() {
        BFSPathFinder finder = new BFSPathFinder();
        Grid grid = GridGenerator.random(80, 80, 0.30, 3L);
        List<PathRequest> requests = RequestGenerator.random(grid, 100, 5L);

        try (ParallelPathfindingEngine engine = new ParallelPathfindingEngine(finder, 4)) {
            List<Path> results = engine.processAll(requests);
            for (int i = 0; i < requests.size(); i++) {
                if (results.get(i).exists()) {
                    assertTrue(PathValidator.isValid(requests.get(i), results.get(i)));
                }
            }
        }
    }

    @Test
    void resultsComeBackInRequestOrder() {
        BFSPathFinder finder = new BFSPathFinder();
        Grid grid = new Grid(50, 50);
        List<PathRequest> requests = RequestGenerator.random(grid, 50, 1L);
        try (ParallelPathfindingEngine engine = new ParallelPathfindingEngine(finder, 4)) {
            List<Path> results = engine.processAll(requests);
            for (int i = 0; i < requests.size(); i++) {
                assertEquals(requests.get(i).start(), results.get(i).getCells().get(0));
            }
        }
    }
}
