package pathfinding.algorithm;

import pathfinding.model.*;
import java.util.*;

/** BFS minimizes number of moves (it ignores cell costs). */
public class BFSPathFinder implements PathFinder {
    @Override public Path findPath(PathRequest request){
        Grid grid=request.grid(); Cell start=request.start(), goal=request.goal();
        if(!grid.isWalkable(start)||!grid.isWalkable(goal)) return Path.empty();
        int rows=grid.getRows(), cols=grid.getCols(), total=rows*cols;
        int s=start.row()*cols+start.col(), g=goal.row()*cols+goal.col();
        int[] parent=new int[total], queue=new int[total]; Arrays.fill(parent,-1);
        int head=0,tail=0; queue[tail++]=s; parent[s]=s;
        while(head<tail){
            int id=queue[head++]; if(id==g) return build(parent,s,g,cols,grid,request.movementRule());
            Cell current=new Cell(id/cols,id%cols);
            for(Cell next:grid.neighbors(current,request.movementRule())){
                int nid=next.row()*cols+next.col(); if(parent[nid]!=-1) continue;
                parent[nid]=id; queue[tail++]=nid;
            }
        }
        return Path.empty();
    }
    private Path build(int[] parent,int s,int g,int cols,Grid grid,MovementRule rule){
        List<Cell> cells=new ArrayList<>(); int at=g;
        while(at!=s){ cells.add(new Cell(at/cols,at%cols)); at=parent[at]; }
        cells.add(new Cell(s/cols,s%cols)); Collections.reverse(cells);
        double cost=0; for(int i=1;i<cells.size();i++) cost+=grid.stepDistance(cells.get(i-1),cells.get(i));
        return new Path(cells,cost);
    }
}
