package pathfinding.engine;

import pathfinding.algorithm.PathFinder;
import pathfinding.model.Grid;
import pathfinding.model.Path;
import pathfinding.model.PathRequest;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Parallel version: every PathRequest becomes a Callable<Path> submitted to a fixed-size
 * thread pool; results are collected in request order through the Futures.
 *
 * <p>Thread safety (no locks needed):
 * <ul>
 *   <li>Each batch works on a private snapshot of every distinct Grid, so a caller that edits
 *       its grid while a batch runs cannot cause a data race.</li>
 *   <li>The PathFinder implementations keep all search state in local variables.</li>
 *   <li>Tasks never write to shared data; each returns its own immutable Path.</li>
 * </ul>
 *
 * <p>Pool sizing: the work is CPU-bound (no I/O, no blocking), so more threads than cores only add
 * context-switch overhead. {@link #recommendedThreads()} returns the number of available cores,
 * and the benchmark also tries 1, 2, 4 and 8 threads to show the effect of the pool size.
 */
public class ParallelPathfindingEngine implements RequestProcessor, AutoCloseable {
    private final PathFinder finder;
    private final int threads;
    private final ExecutorService pool;

    /** Pool size that suits CPU-bound searches: one thread per available core. */
    public static int recommendedThreads() {
        return Runtime.getRuntime().availableProcessors();
    }

    public ParallelPathfindingEngine(PathFinder finder) {
        this(finder, recommendedThreads());
    }

    public ParallelPathfindingEngine(PathFinder finder, int threads) {
        if (finder == null) {
            throw new IllegalArgumentException("finder is required");
        }
        if (threads <= 0) {
            throw new IllegalArgumentException("threads must be positive");
        }
        this.finder = finder;
        this.threads = threads;
        this.pool = Executors.newFixedThreadPool(threads);
    }

    @Override
    public List<Path> processAll(List<PathRequest> requests) {
        List<PathRequest> snapshots = snapshot(requests);

        // 1) Submit one independent task per request.
        List<Future<Path>> futures = new ArrayList<>(snapshots.size());
        for (PathRequest request : snapshots) {
            Callable<Path> task = () -> finder.findPath(request);
            futures.add(pool.submit(task));
        }

        // 2) Collect results IN ORDER; get() blocks until that task is done.
        List<Path> results = new ArrayList<>(snapshots.size());
        try {
            for (Future<Path> future : futures) {
                results.add(future.get());
            }
        } catch (InterruptedException e) {
            cancelAll(futures);
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for results", e);
        } catch (ExecutionException e) {
            cancelAll(futures);
            throw new IllegalStateException("A pathfinding task failed", e.getCause());
        }
        return results;
    }

    /** Copies each distinct grid once (identity-based) and points the requests at the copies. */
    private static List<PathRequest> snapshot(List<PathRequest> requests) {
        Map<Grid, Grid> copies = new IdentityHashMap<>();
        List<PathRequest> result = new ArrayList<>(requests.size());
        for (PathRequest request : requests) {
            Grid copy = copies.computeIfAbsent(request.grid(), Grid::copy);
            result.add(new PathRequest(copy, request.start(), request.goal(), request.movementRule()));
        }
        return result;
    }

    private static void cancelAll(List<Future<Path>> futures) {
        for (Future<Path> future : futures) {
            future.cancel(true);
        }
    }

    @Override
    public String name() {
        return "parallel(" + threads + ")";
    }

    @Override
    public void close() {
        pool.shutdown();
        try {
            if (!pool.awaitTermination(5, TimeUnit.SECONDS)) {
                pool.shutdownNow();
            }
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
