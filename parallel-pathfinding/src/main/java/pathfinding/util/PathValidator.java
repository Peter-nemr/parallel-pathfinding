package pathfinding.util;

import pathfinding.model.*;
import java.util.List;

/** Independent legality check for a path and its request movement rules. */
public final class PathValidator {
    private PathValidator() {}
    public static boolean isValid(PathRequest request,Path path){
        if(!path.exists()) return false;
        List<Cell> cells=path.getCells(); Grid grid=request.grid();
        if(!cells.get(0).equals(request.start())||!cells.get(cells.size()-1).equals(request.goal())) return false;
        for(int i=0;i<cells.size();i++){
            Cell current=cells.get(i); if(!grid.isWalkable(current)) return false;
            if(i>0){
                Cell prev=cells.get(i-1); int dr=Math.abs(current.row()-prev.row()),dc=Math.abs(current.col()-prev.col());
                if(dr>1||dc>1||dr+dc==0) return false;
                if(request.movementRule()==MovementRule.FOUR_DIRECTIONS && dr+dc!=1) return false;
                if(dr==1&&dc==1&&(!grid.isWalkable(prev.row(),current.col())||!grid.isWalkable(current.row(),prev.col()))) return false;
            }
        }
        return true;
    }
}
