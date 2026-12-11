package pathfinding.model;

import java.util.ArrayList;
import java.util.List;

/** Mutable map. Pathfinding requests should read a grid that is not being edited concurrently. */
public class Grid {
    private static final int[][] FOUR = {{-1,0},{1,0},{0,-1},{0,1}};
    private static final int[][] EIGHT = {{-1,0},{1,0},{0,-1},{0,1},{-1,-1},{-1,1},{1,-1},{1,1}};
    private final int rows, cols;
    private final boolean[][] blocked;
    private final double[][] terrainCost;

    public Grid(int rows, int cols) {
        if (rows <= 0 || cols <= 0) throw new IllegalArgumentException("Grid size must be positive");
        this.rows = rows; this.cols = cols;
        blocked = new boolean[rows][cols];
        terrainCost = new double[rows][cols];
        for (int r=0;r<rows;r++) java.util.Arrays.fill(terrainCost[r], 1.0);
    }
    /** Independent deep copy (walls and cell costs), so a snapshot can be read from other threads. */
    public Grid copy(){
        Grid g=new Grid(rows,cols);
        for(int r=0;r<rows;r++){
            System.arraycopy(blocked[r],0,g.blocked[r],0,cols);
            System.arraycopy(terrainCost[r],0,g.terrainCost[r],0,cols);
        }
        return g;
    }
    public int getRows(){ return rows; }
    public int getCols(){ return cols; }
    public boolean inBounds(int r,int c){ return r>=0 && r<rows && c>=0 && c<cols; }
    public boolean inBounds(Cell c){ return inBounds(c.row(),c.col()); }
    public void setBlocked(int r,int c,boolean value){ checkBounds(r,c); blocked[r][c]=value; }
    public boolean isBlocked(int r,int c){ return !inBounds(r,c) || blocked[r][c]; }
    public boolean isWalkable(int r,int c){ return inBounds(r,c) && !blocked[r][c]; }
    public boolean isWalkable(Cell c){ return isWalkable(c.row(),c.col()); }
    public void setTerrainCost(int r,int c,double cost){
        checkBounds(r,c);
        if (!Double.isFinite(cost) || cost < 1.0) throw new IllegalArgumentException("Terrain cost must be finite and >= 1");
        terrainCost[r][c]=cost;
    }
    public double getTerrainCost(int r,int c){ checkBounds(r,c); return terrainCost[r][c]; }
    public boolean isWeighted(int r,int c){ return terrainCost[r][c] > 1.0; }
    /** True if at least one cell costs more than 1 (BFS is then not optimal; use Dijkstra). */
    public boolean hasWeights(){
        for(int r=0;r<rows;r++) for(int c=0;c<cols;c++) if(terrainCost[r][c]>1.0) return true;
        return false;
    }
    public void clear(){ for(int r=0;r<rows;r++){ java.util.Arrays.fill(blocked[r],false); java.util.Arrays.fill(terrainCost[r],1.0); } }
    public int walkableCount(){ int n=0; for(int r=0;r<rows;r++) for(int c=0;c<cols;c++) if(!blocked[r][c]) n++; return n; }
    public List<Cell> neighbors(Cell cell){ return neighbors(cell,MovementRule.FOUR_DIRECTIONS); }
    public List<Cell> neighbors(Cell cell, MovementRule rule){
        List<Cell> result=new ArrayList<>(rule==MovementRule.FOUR_DIRECTIONS?4:8);
        int[][] directions=rule==MovementRule.FOUR_DIRECTIONS?FOUR:EIGHT;
        for(int[] d:directions){
            int nr=cell.row()+d[0], nc=cell.col()+d[1];
            if(!isWalkable(nr,nc)) continue;
            // Prevent diagonal corner cutting through either adjacent wall.
            if(d[0]!=0 && d[1]!=0 && (!isWalkable(cell.row()+d[0],cell.col()) || !isWalkable(cell.row(),cell.col()+d[1]))) continue;
            result.add(new Cell(nr,nc));
        }
        return result;
    }
    /** Geometric length of one step: 1 for straight moves, sqrt(2) for diagonal moves. Ignores cell costs. */
    public double stepDistance(Cell from, Cell to){
        int dr=Math.abs(from.row()-to.row()), dc=Math.abs(from.col()-to.col());
        return (dr==1 && dc==1)?Math.sqrt(2.0):1.0;
    }
    /** Weighted cost to enter destination: step distance multiplied by the destination cell cost. */
    public double moveCost(Cell from, Cell to){
        return stepDistance(from,to) * getTerrainCost(to.row(),to.col());
    }
    /** Sum of the cell costs a route pays (used to compare routes; not an objective for BFS/Dijkstra). */
    public double weightedCostOf(java.util.List<Cell> cells){
        double sum=0; for(int i=1;i<cells.size();i++) sum+=moveCost(cells.get(i-1),cells.get(i)); return sum;
    }
    private void checkBounds(int r,int c){ if(!inBounds(r,c)) throw new IndexOutOfBoundsException("Cell ("+r+","+c+") is outside the grid"); }
}
