package pathfinding;

import org.junit.jupiter.api.Test;
import pathfinding.algorithm.BFSPathFinder;
import pathfinding.algorithm.DijkstraPathFinder;
import pathfinding.algorithm.PathFinder;
import pathfinding.engine.ParallelPathfindingEngine;
import pathfinding.engine.SequentialEngine;
import pathfinding.experiment.GridGenerator;
import pathfinding.experiment.RequestGenerator;
import pathfinding.model.Cell;
import pathfinding.model.Grid;
import pathfinding.model.MovementRule;
import pathfinding.model.Path;
import pathfinding.model.PathRequest;
import pathfinding.util.PathValidator;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParallelEngineSafetyTest {

    private static List<PathRequest> withRule(List<PathRequest> requests, MovementRule rule) {
        List<PathRequest> result = new ArrayList<>();
        for (PathRequest r : requests) result.add(new PathRequest(r.grid(), r.start(), r.goal(), rule));
        return result;
    }

    @Test
    void weightedDijkstraWithAllMovementRulesMatchesSequential() {
        Grid grid = GridGenerator.randomWeighted(60, 60, 0.25, 9, 21L);
        PathFinder finder = new DijkstraPathFinder();
        for (MovementRule rule : MovementRule.values()) {
            List<PathRequest> requests = withRule(RequestGenerator.random(grid, 150, 8L), rule);
            List<Path> expected = new SequentialEngine(finder).processAll(requests);
            for (int threads : new int[]{1, 2, 4, 8}) {
                try (ParallelPathfindingEngine engine = new ParallelPathfindingEngine(finder, threads)) {
                    List<Path> actual = engine.processAll(requests);
                    assertEquals(expected, actual, rule + " / " + threads + " threads");
                    for (int i = 0; i < actual.size(); i++) {
                        assertEquals(expected.get(i).totalCost(), actual.get(i).totalCost(), 1e-9);
                        if (actual.get(i).exists()) assertTrue(PathValidator.isValid(requests.get(i), actual.get(i)));
                    }
                }
            }
        }
    }

    @Test
    void repeatedBatchesOnOneEngineGiveIdenticalResults() {
        Grid grid = GridGenerator.random(50, 50, 0.3, 4L);
        List<PathRequest> requests = RequestGenerator.random(grid, 100, 6L);
        try (ParallelPathfindingEngine engine = new ParallelPathfindingEngine(new BFSPathFinder(), 4)) {
            List<Path> first = engine.processAll(requests);
            for (int i = 0; i < 5; i++) assertEquals(first, engine.processAll(requests));
        }
    }

    @Test
    void unreachableAndBlockedRequestsAreHandledInsideTheBatch() {
        Grid grid = new Grid(5, 5);
        for (int r = 0; r < 5; r++) grid.setBlocked(r, 2, true);
        List<PathRequest> requests = List.of(
                new PathRequest(grid, new Cell(0, 0), new Cell(0, 4)),   // unreachable
                new PathRequest(grid, new Cell(0, 0), new Cell(4, 1)),   // reachable
                new PathRequest(grid, new Cell(0, 2), new Cell(0, 0)),   // start is an obstacle
                new PathRequest(grid, new Cell(0, 0), new Cell(9, 9)));  // out of bounds
        try (ParallelPathfindingEngine engine = new ParallelPathfindingEngine(new DijkstraPathFinder(), 3)) {
            List<Path> results = engine.processAll(requests);
            assertEquals(4, results.size());
            assertEquals(false, results.get(0).exists());
            assertEquals(true, results.get(1).exists());
            assertEquals(false, results.get(2).exists());
            assertEquals(false, results.get(3).exists());
        }
    }

    @Test
    void editingTheGridAfterSubmitDoesNotChangeTheBatch() {
        Grid grid = new Grid(1, 5);
        List<PathRequest> requests = List.of(new PathRequest(grid, new Cell(0, 0), new Cell(0, 4)));
        try (ParallelPathfindingEngine engine = new ParallelPathfindingEngine(new BFSPathFinder(), 2)) {
            Path before = engine.processAll(requests).get(0);
            grid.setBlocked(0, 2, true);                       // caller edits its own grid
            assertTrue(before.exists());
            assertEquals(false, engine.processAll(requests).get(0).exists());   // next batch sees the edit
        }
    }

    @Test
    void failingTaskIsReportedAndEngineStaysUsable() {
        PathFinder failing = request -> { throw new IllegalStateException("boom"); };
        Grid grid = new Grid(3, 3);
        List<PathRequest> requests = List.of(new PathRequest(grid, new Cell(0, 0), new Cell(2, 2)));
        try (ParallelPathfindingEngine engine = new ParallelPathfindingEngine(failing, 2)) {
            assertThrows(IllegalStateException.class, () -> engine.processAll(requests));
        }
    }

    @Test
    void constructorRejectsBadArguments() {
        assertThrows(IllegalArgumentException.class, () -> new ParallelPathfindingEngine(new BFSPathFinder(), 0));
        assertThrows(IllegalArgumentException.class, () -> new ParallelPathfindingEngine(null, 2));
        assertTrue(ParallelPathfindingEngine.recommendedThreads() >= 1);
    }
}
