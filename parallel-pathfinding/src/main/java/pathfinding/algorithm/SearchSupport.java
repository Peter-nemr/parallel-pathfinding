package pathfinding.algorithm;

import pathfinding.model.*;
import java.util.*;

/** Weighted shortest-path search (Dijkstra) over cell costs. */
final class SearchSupport {
    private SearchSupport() {}
    private record Entry(Cell cell,double g) {}
    static Path search(PathRequest request){
        Grid grid=request.grid(); Cell start=request.start(), goal=request.goal();
        if(!grid.isWalkable(start)||!grid.isWalkable(goal)) return Path.empty();
        int rows=grid.getRows(), cols=grid.getCols(), size=rows*cols;
        double[] best=new double[size]; Arrays.fill(best,Double.POSITIVE_INFINITY);
        int[] parent=new int[size]; Arrays.fill(parent,-1);
        int startId=start.row()*cols+start.col(), goalId=goal.row()*cols+goal.col();
        PriorityQueue<Entry> open=new PriorityQueue<>(Comparator.comparingDouble(Entry::g));
        best[startId]=0; parent[startId]=startId;
        open.add(new Entry(start,0));
        while(!open.isEmpty()){
            Entry current=open.poll(); int id=current.cell().row()*cols+current.cell().col();
            if(current.g()>best[id]+1e-10) continue;
            if(id==goalId) return build(parent,startId,goalId,cols,best[goalId]);
            for(Cell next:grid.neighbors(current.cell(),request.movementRule())){
                int nid=next.row()*cols+next.col();
                double candidate=best[id]+grid.moveCost(current.cell(),next);
                if(candidate+1e-10<best[nid]){
                    best[nid]=candidate; parent[nid]=id;
                    open.add(new Entry(next,candidate));
                }
            }
        }
        return Path.empty();
    }
    private static Path build(int[] parent,int start,int goal,int cols,double cost){
        List<Cell> cells=new ArrayList<>(); int at=goal;
        while(at!=start){ if(at<0||parent[at]<0) return Path.empty(); cells.add(new Cell(at/cols,at%cols)); at=parent[at]; }
        cells.add(new Cell(start/cols,start%cols)); Collections.reverse(cells); return new Path(cells,cost);
    }
}
