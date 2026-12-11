# Parallel Pathfinding on a Grid: Report

## 1. Problem
Given a 2D grid with obstacles (and optionally different cell costs), find the best route between a
start and a goal cell. Many such requests are independent, so a whole batch can be solved in parallel.

## 2. Architecture (OOP separation)
| Part | Classes | Responsibility |
|---|---|---|
| Grid / model | `Grid`, `Cell`, `Path`, `PathRequest`, `MovementRule` | Data only: obstacles, cell costs, neighbours, immutable results |
| Algorithms | `PathFinder` (interface), `BFSPathFinder`, `DijkstraPathFinder`, `PathFinders` | One class per algorithm; `PathFinders.forGrid` picks BFS or Dijkstra |
| Engine | `RequestProcessor`, `SequentialEngine`, `ParallelPathfindingEngine` | Runs a batch of requests (one thread, or a thread pool) |
| Runner / experiment | `Main`, `PathfindingExperiment`, `BenchmarkRunner`, `GridGenerator`, `RequestGenerator` | Builds data, runs and times experiments, writes the CSV |
| Validation | `GridValidator`, `PathValidator` | Grid and endpoint checks before the search; legality check of a finished path |

## 3. Algorithms

### 3.1 BFS (breadth-first search)
BFS keeps a FIFO queue. It starts at the start cell and visits cells in rings: all cells 1 move away,
then 2 moves away, and so on. The first time it reaches the goal, that route has the **fewest moves**.
Each cell stores its `parent`, so the route is rebuilt by walking from the goal back to the start and
reversing the list. Complexity is O(V + E) = O(rows x cols).
BFS ignores cell costs, so it is only the correct algorithm for **unweighted** grids.

### 3.2 Dijkstra
Dijkstra keeps a priority queue ordered by the cost of the route found so far. It repeatedly takes the
cheapest cell, and tries to improve its neighbours: `cost(neighbour) = cost(cell) + moveCost`.
`moveCost = destination cell cost (1-9) x step distance` (1 straight, sqrt(2) diagonal).
Because all costs are positive, the first time the goal leaves the queue its cost is the minimum.
Outdated queue entries are skipped, and `parent` links rebuild the route. Complexity is
O(E log V) = O(rows x cols x log(rows x cols)).

### 3.3 Which one to use
| Grid | Algorithm | Why |
|---|---|---|
| All cells cost 1 | BFS | Same answer as Dijkstra (fewest moves) and cheaper (no priority queue) |
| Some cells cost more | Dijkstra | BFS would take the shortest route in moves, not in cost |

`PathFinders.forGrid(grid)` makes this choice automatically. In the benchmark both are run on the
same weighted grid to compare them: BFS is faster, but its routes cost more
(avg cost 1734.86 vs 1373.55 for Dijkstra on 200 requests; Dijkstra takes slightly more steps, 366.74 vs 345.97).

## 4. Validation
* `GridValidator`: grid size, at least one walkable cell, valid cell costs (finite, >= 1), and request
  endpoints that are inside the grid and not on an obstacle. Invalid endpoints give `Path.empty()`.
* `PathValidator`: a finished path starts at the start, ends at the goal, never touches an obstacle,
  only makes legal moves for the rule (4 or 8 directions) and never cuts a corner diagonally.
* **Unreachable goals** return an empty path (`Path.exists() == false`); this is tested for BFS and Dijkstra.
* The tests also compare Dijkstra with an independent Bellman-Ford reference on random weighted grids.

## 5. Parallel design
* **What is parallel:** each `PathRequest` is independent, so each one becomes a `Callable<Path>` submitted
  to an `ExecutorService`. Results are read from the `Future`s in request order, so parallel output
  equals sequential output.
* **No shared mutable state / races:** the finders keep all search state in local variables; every task
  returns its own immutable `Path`; and each batch runs on a private snapshot (`Grid.copy()`) of the
  grid, so editing the grid during a batch cannot cause a race. No locks are used, so there is no lock contention.
* **Pool size:** the work is CPU-bound, so a fixed pool of about one thread per core is right
  (`ParallelPathfindingEngine.recommendedThreads()`). More threads than cores only add context switching.
  The benchmark tries 1, 2, 4 and 8 threads (and the core count) to show this.
* **Lifecycle:** the engine is `AutoCloseable` (`shutdown`, then `shutdownNow` after a timeout); if a task
  fails, the other tasks are cancelled and the error is reported.

## 6. Benchmark
Setup: 500x500 grid, 25% obstacles, cell costs 1-9, 4-direction moves, seed 42; batches of 10, 50, 100
and 200 requests; 2 warm-up runs, then the average of 3 timed runs (`mvn compile exec:java` uses 5).
Every parallel result is compared with the sequential one and checked by `PathValidator` (`verified = true` in all rows).
Full data: `data/results.csv`.

**Measured on a machine with 1 CPU core.** With one core, threads cannot run at the same time, so the
speedup is about 1.0 (0.82 to 1.02) and extra threads only add small overhead. This is the expected result,
not a bug: the parallel version needs several cores to be faster.

| Algorithm | Requests | Sequential (ms) | Parallel, 1 thread (ms) | Parallel, 8 threads (ms) | Throughput, 1 thread (req/s) |
|---|---|---|---|---|---|
| BFS | 10 | 39.99 | 41.22 | 46.27 | 242.6 |
| BFS | 100 | 438.10 | 462.31 | 525.00 | 216.3 |
| BFS | 200 | 890.69 | 909.88 | 1068.09 | 219.8 |
| Dijkstra | 10 | 141.55 | 142.67 | 156.55 | 70.1 |
| Dijkstra | 100 | 1554.65 | 1578.58 | 1704.16 | 63.3 |
| Dijkstra | 200 | 3215.52 | 3322.39 | 3563.19 | 60.2 |

Observations: Dijkstra is about 3.5x slower than BFS per request (priority queue and more work per cell).
Throughput is stable as the batch grows, which is what independent tasks should do.
**To get the multi-core numbers, run `mvn compile exec:java` on a multi-core computer and paste the new
table here.** (On N cores, the speedup is expected to approach N for large batches.)

## 7. Testing
`mvn test` runs 43 JUnit tests: BFS and Dijkstra (empty/unreachable/blocked/out-of-bounds/start = goal),
path reconstruction and cost, optimality against Bellman-Ford, 4 and 8 directions (no corner cutting),
`GridValidator`, `PathValidator`, and parallel-vs-sequential equality for 1, 2, 4 and 8 threads.
