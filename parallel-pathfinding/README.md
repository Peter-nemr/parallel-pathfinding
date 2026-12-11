# Parallel Pathfinding on a Grid (Java)

CS471 Parallel Processing project: shortest paths (BFS) on a 2D grid with obstacles,
then many independent path requests solved in parallel with `ExecutorService` + `Callable<Path>` + `Future`.

## Structure
| Package | Responsibility |
|---|---|
| `model` | `Cell`, `Grid`, `Path`, `PathRequest` (data only) |
| `algorithm` | `PathFinder` interface, `BFSPathFinder`, `DijkstraPathFinder`, `PathFinders` (picks BFS or Dijkstra for a grid) |
| `engine` | `RequestProcessor`, `SequentialEngine`, `ParallelPathfindingEngine` |
| `experiment` | `GridGenerator`, `RequestGenerator`, `PathfindingExperiment` (benchmark) |
| `util` | `GridValidator` (grid/obstacle/endpoint checks), `PathValidator` (path legality) |
| `gui` | `PathfindingGui` (bonus Swing visualizer, includes a Benchmark dialog) |

> Benchmark: `mvn compile exec:java` now compares BFS and Dijkstra on a weighted grid (writes data/results.csv with an algorithm column). The included results.csv was measured on a 1-core machine.

Full write-up (algorithms, parallel design, benchmark results): [docs/REPORT.md](docs/REPORT.md)

## Run (Maven, Java 17+)
```
mvn test                              # unit tests
mvn compile exec:java                 # full benchmark -> data/results.csv
mvn compile exec:java -Dexec.args=demo
mvn compile exec:java -Dexec.args=gui
```

## Run (plain javac)
```
javac -d out $(find src/main -name "*.java")      # Linux/Mac
java -cp out pathfinding.Main                     # benchmark
java -cp out pathfinding.Main demo
java -cp out pathfinding.Main gui
```
On Windows PowerShell:
```
javac -d out (Get-ChildItem -Recurse src/main -Filter *.java).FullName
```

## Design notes
- Each batch runs on a private `Grid.copy()` snapshot, and the finders keep all their state in local variables,
  so independent requests can run on different threads with no locks. The pool is sized to the CPU core count (work is CPU-bound).
- Results are collected in request order via the `Future` list, so parallel output equals sequential output.
- Benchmark: 2 warm-up runs, then averaged timed runs; reports speedup and throughput (requests/s);
  every parallel result is compared with the sequential one and validated by `PathValidator`.

## Advanced pathfinding features

Run the interactive visualizer with program argument `gui` (or `mvn exec:java -Dexec.args="gui"`).

- **BFS** minimizes the number of moves and is intended for unweighted maps.
- **Dijkstra** minimizes accumulated cell cost (the only algorithm that uses cell costs).
- **Terrain weights:** Alt-click a walkable cell to toggle mud (entry cost 5) and normal terrain (cost 1).
- **Movement:** choose four-directional or eight-directional movement. Diagonal movement costs sqrt(2) times the destination terrain weight. Diagonal corner-cutting is prevented.
- **Editing:** click toggles a wall; Shift-click moves START; Ctrl-click moves GOAL. Use Random walls, Random mud and Clear map controls.

The 3-argument `PathRequest` constructor remains supported and defaults to four-directional movement for compatibility with existing callers.


## Numeric cell costs (only Dijkstra uses them)

Every cell has an integer entry cost from **1 to 9**. The numbers are **hidden by default**; press the **Show costs** button (it turns into **Hide costs**) to draw the number and an orange tint on every cell. Use **Random cell costs (1-9)** to generate a new cost map, or **Alt + click** a cell to re-roll just that cell. A normal click toggles a wall; Shift + click selects the start; Ctrl + click selects the goal.

| Algorithm | Uses cell costs? | Minimizes |
|---|---|---|
| BFS | No | number of steps |
| **Dijkstra** | **Yes** | accumulated cost: destination cell cost x step distance (1 straight, sqrt(2) diagonal) |

For BFS the status bar also shows "cell costs on this route", i.e. what its route would cost Dijkstra, so the difference is easy to compare.

## Benchmark inside the GUI

Press the **Benchmark** button in the toolbar. In the dialog choose the algorithm (BFS, Dijkstra or Both), the number of random requests and the number of timed runs, then press **Run benchmark**.

- It runs on a snapshot of the current map (walls, cell costs and the selected movement rule), so you can keep editing the map while it runs.
- Each row is shown as soon as it finishes: sequential time, parallel time, speedup, throughput and whether the parallel result matched the sequential one and passed `PathValidator`.
- Thread counts tested: 1, 2, 4, 8 and the number of CPU cores. Closing the dialog cancels a running benchmark.
- The work runs in a `SwingWorker`, so the window stays responsive. The logic is in `experiment/BenchmarkRunner`.
