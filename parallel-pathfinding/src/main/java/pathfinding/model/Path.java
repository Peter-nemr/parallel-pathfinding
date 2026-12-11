package pathfinding.model;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Immutable route: ordered cells from start to goal plus the accumulated movement cost. */
public class Path {
    private final List<Cell> cells;
    private final double totalCost;

    /** Unweighted route: the cost is the number of steps. */
    public Path(List<Cell> cells) {
        this(cells, Math.max(0, cells.size() - 1));
    }

    public Path(List<Cell> cells, double totalCost) {
        this.cells = Collections.unmodifiableList(List.copyOf(cells));
        this.totalCost = this.cells.isEmpty() ? 0 : totalCost;
    }

    public static Path empty() {
        return new Path(List.of(), 0);
    }

    public boolean exists() {
        return !cells.isEmpty();
    }

    /** Number of cells on the route (steps = length() - 1). */
    public int length() {
        return cells.size();
    }

    public List<Cell> getCells() {
        return cells;
    }

    public double totalCost() {
        return totalCost;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Path other && cells.equals(other.cells);
    }

    @Override
    public int hashCode() {
        return cells.hashCode();
    }

    @Override
    public String toString() {
        if (!exists()) {
            return "Path[no path]";
        }
        return "Path[steps=" + (length() - 1)
                + ", cost=" + String.format(Locale.ROOT, "%.2f", totalCost)
                + ", cells=" + cells + "]";
    }
}
