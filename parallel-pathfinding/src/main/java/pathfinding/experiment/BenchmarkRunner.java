package pathfinding.experiment;

import pathfinding.algorithm.PathFinder;
import pathfinding.engine.ParallelPathfindingEngine;
import pathfinding.engine.RequestProcessor;
import pathfinding.engine.SequentialEngine;
import pathfinding.model.Grid;
import pathfinding.model.MovementRule;
import pathfinding.model.Path;
import pathfinding.model.PathRequest;
import pathfinding.util.PathValidator;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Reusable sequential-vs-parallel benchmark that returns its results as data (used by the GUI).
 * Same method as {@link PathfindingExperiment}: warm-up runs, averaged timed runs, and every
 * parallel result is compared with the sequential one and validated.
 */
public final class BenchmarkRunner {
    private static final int WARMUP_RUNS = 2;

    private BenchmarkRunner() { }

    public record Row(String algorithm, int requests, int threads, double seqMs, double parMs,
                      double speedup, double throughput, boolean verified) { }

    /**
     * @param grid      a grid nobody is editing (pass {@link Grid#copy()} from the GUI)
     * @param cancelled polled between measurements; return true to stop early
     * @param onRow     called as soon as each row is finished
     */
    public static List<Row> run(Grid grid, MovementRule rule, Map<String, PathFinder> algorithms,
                                int requestCount, int[] threadCounts, int runs, long seed,
                                BooleanSupplier cancelled, Consumer<Row> onRow) {
        List<Row> rows = new ArrayList<>();
        List<PathRequest> requests = new ArrayList<>(requestCount);
        for (PathRequest r : RequestGenerator.random(grid, requestCount, seed + requestCount)) {
            requests.add(new PathRequest(r.grid(), r.start(), r.goal(), rule));
        }
        for (Map.Entry<String, PathFinder> entry : algorithms.entrySet()) {
            RequestProcessor sequential = new SequentialEngine(entry.getValue());
            double seqMs = averageMs(sequential, requests, runs);
            List<Path> expected = sequential.processAll(requests);
            for (int threads : threadCounts) {
                if (cancelled.getAsBoolean()) return rows;
                try (ParallelPathfindingEngine parallel = new ParallelPathfindingEngine(entry.getValue(), threads)) {
                    double parMs = averageMs(parallel, requests, runs);
                    boolean verified = verify(requests, expected, parallel.processAll(requests));
                    Row row = new Row(entry.getKey(), requestCount, threads, seqMs, parMs,
                            seqMs / parMs, requestCount / (parMs / 1000.0), verified);
                    rows.add(row);
                    onRow.accept(row);
                }
            }
        }
        return rows;
    }

    private static double averageMs(RequestProcessor processor, List<PathRequest> requests, int runs) {
        for (int i = 0; i < WARMUP_RUNS; i++) processor.processAll(requests);
        long total = 0;
        for (int i = 0; i < runs; i++) {
            long t0 = System.nanoTime();
            processor.processAll(requests);
            total += System.nanoTime() - t0;
        }
        return total / (double) runs / 1_000_000.0;
    }

    private static boolean verify(List<PathRequest> requests, List<Path> expected, List<Path> actual) {
        if (!expected.equals(actual)) return false;
        for (int i = 0; i < requests.size(); i++) {
            Path path = actual.get(i);
            if (path.exists() && !PathValidator.isValid(requests.get(i), path)) return false;
        }
        return true;
    }
}
