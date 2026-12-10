package pathfinding.experiment;

import pathfinding.algorithm.BFSPathFinder;
import pathfinding.algorithm.PathFinder;
import pathfinding.engine.ParallelPathfindingEngine;
import pathfinding.engine.RequestProcessor;
import pathfinding.engine.SequentialEngine;
import pathfinding.model.Grid;
import pathfinding.model.Path;
import pathfinding.model.PathRequest;
import pathfinding.util.PathValidator;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintWriter;
import java.util.List;
import java.util.TreeSet;

/**
 * Runs the benchmark: for each batch size and each thread count it measures
 * sequential vs parallel time (after warm-up, averaged over several runs),
 * checks that both give identical valid paths, then prints a table and saves a CSV.
 */
public class PathfindingExperiment {
    private static final int WARMUP_RUNS = 2;

    private final PathFinder finder = new BFSPathFinder();

    /** Default experiment used by Main. */
    public void runDefault() {
        TreeSet<Integer> threadCounts = new TreeSet<>(List.of(1, 2, 4, 8));
        threadCounts.add(Runtime.getRuntime().availableProcessors());
        run(500, 500, 0.25, 42L,
                new int[]{10, 50, 100, 500},
                threadCounts.stream().mapToInt(Integer::intValue).toArray(),
                5,
                "data/results.csv");
    }

    public void run(int rows, int cols, double density, long seed,
                    int[] requestCounts, int[] threadCounts, int runs, String csvFile) {
        Grid grid = GridGenerator.random(rows, cols, density, seed);
        System.out.printf("Grid %dx%d, wall density %.0f%%, %d CPU cores, %d timed runs%n%n",
                rows, cols, density * 100, Runtime.getRuntime().availableProcessors(), runs);
        System.out.printf("%-9s %-8s %-11s %-11s %-9s %-14s %-9s%n",
                "requests", "threads", "seq (ms)", "par (ms)", "speedup", "throughput/s", "verified");

        StringBuilder csv = new StringBuilder("requests,threads,seq_ms,par_ms,speedup,throughput_req_per_s,verified\n");
        RequestProcessor sequential = new SequentialEngine(finder);

        for (int count : requestCounts) {
            List<PathRequest> requests = RequestGenerator.random(grid, count, seed + count);
            double seqMs = averageMs(sequential, requests, runs);
            List<Path> expected = sequential.processAll(requests);

            for (int threads : threadCounts) {
                try (ParallelPathfindingEngine parallel = new ParallelPathfindingEngine(finder, threads)) {
                    double parMs = averageMs(parallel, requests, runs);
                    boolean verified = verify(requests, expected, parallel.processAll(requests));
                    double speedup = seqMs / parMs;
                    double throughput = count / (parMs / 1000.0);

                    System.out.printf("%-9d %-8d %-11.2f %-11.2f %-9.2f %-14.1f %-9s%n",
                            count, threads, seqMs, parMs, speedup, throughput, verified);
                    csv.append(String.format("%d,%d,%.3f,%.3f,%.3f,%.1f,%s%n",
                            count, threads, seqMs, parMs, speedup, throughput, verified));
                }
            }
        }
        writeCsv(csvFile, csv.toString());
    }

    /** Warm up the JIT, then return the average time of several timed runs in milliseconds. */
    private double averageMs(RequestProcessor processor, List<PathRequest> requests, int runs) {
        for (int i = 0; i < WARMUP_RUNS; i++) {
            processor.processAll(requests);
        }
        long total = 0;
        for (int i = 0; i < runs; i++) {
            long t0 = System.nanoTime();
            processor.processAll(requests);
            total += System.nanoTime() - t0;
        }
        return total / (double) runs / 1_000_000.0;
    }

    /** Parallel results must equal sequential ones, and every found path must be legal. */
    private boolean verify(List<PathRequest> requests, List<Path> expected, List<Path> actual) {
        if (!expected.equals(actual)) return false;
        for (int i = 0; i < requests.size(); i++) {
            Path path = actual.get(i);
            if (path.exists() && !PathValidator.isValid(requests.get(i), path)) {
                return false;
            }
        }
        return true;
    }

    private void writeCsv(String fileName, String content) {
        File file = new File(fileName);
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }
        try (PrintWriter out = new PrintWriter(file)) {
            out.print(content);
            System.out.println("\nResults saved to " + file.getPath());
        } catch (FileNotFoundException e) {
            System.err.println("Could not write CSV: " + e.getMessage());
        }
    }
}
