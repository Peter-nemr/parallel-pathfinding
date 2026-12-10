package pathfinding.model;

import java.util.Collections;
import java.util.List;

/** Ordered cells from start to goal, with the accumulated movement cost. */
public class Path {
    private final List<Cell> cells;
    private final double totalCost;
    public Path(List<Cell> cells){ this(cells, Math.max(0,cells.size()-1)); }
    public Path(List<Cell> cells,double totalCost){
        this.cells=Collections.unmodifiableList(List.copyOf(cells));
        this.totalCost=this.cells.isEmpty()?0:totalCost;
    }
    public static Path empty(){ return new Path(List.of(),0); }
    public boolean exists(){ return !cells.isEmpty(); }
    public int length(){ return cells.size(); }
    public List<Cell> getCells(){ return cells; }
    public double totalCost(){ return totalCost; }
    @Override public boolean equals(Object o){ return o instanceof Path p && cells.equals(p.cells); }
    @Override public int hashCode(){ return cells.hashCode(); }
    @Override public String toString(){ return exists()?"Path[steps="+(length()-1)+", cost="+String.format(java.util.Locale.ROOT,"%.2f",totalCost)+", cells="+cells+"]":"Path[no path]"; }
}
