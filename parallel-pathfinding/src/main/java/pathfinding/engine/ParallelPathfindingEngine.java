package pathfinding.engine;

import pathfinding.algorithm.PathFinder;
import pathfinding.model.Path;
import pathfinding.model.PathRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Parallel version: every PathRequest becomes a Callable<Path> submitted to a
 * fixed-size thread pool. Requests are independent and the Grid is read-only,
 * so no locks or shared mutable state are needed.
 */
public class ParallelPathfindingEngine implements RequestProcessor, AutoCloseable {
    private final PathFinder finder;
    private final int threads;
    private final ExecutorService pool;

    public ParallelPathfindingEngine(PathFinder finder, int threads) {
        if (threads <= 0) {
            throw new IllegalArgumentException("threads must be positive");
        }
        this.finder = finder;
        this.threads = threads;
        this.pool = Executors.newFixedThreadPool(threads);
    }

    @Override
    public List<Path> processAll(List<PathRequest> requests) {
        // 1) Submit all tasks (they start running immediately in the pool)
        List<Future<Path>> futures = new ArrayList<>(requests.size());
        for (PathRequest request : requests) {
            Callable<Path> task = () -> finder.findPath(request);
            futures.add(pool.submit(task));
        }

        // 2) Collect results IN ORDER; get() blocks until that task is done
        List<Path> results = new ArrayList<>(requests.size());
        try {
            for (Future<Path> future : futures) {
                results.add(future.get());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for results", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("A pathfinding task failed", e.getCause());
        }
        return results;
    }

    @Override
    public String name() { return "parallel(" + threads + ")"; }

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
