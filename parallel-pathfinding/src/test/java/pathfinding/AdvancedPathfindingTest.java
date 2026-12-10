package pathfinding;

import org.junit.jupiter.api.Test;
import pathfinding.algorithm.*;
import pathfinding.model.*;
import pathfinding.util.PathValidator;
import static org.junit.jupiter.api.Assertions.*;

class AdvancedPathfindingTest {
    @Test void dijkstraAvoidsExpensiveTerrain(){
        Grid grid=new Grid(3,5);
        for(int c=1;c<4;c++) grid.setTerrainCost(1,c,8);
        PathRequest request=new PathRequest(grid,new Cell(1,0),new Cell(1,4));
        Path path=new DijkstraPathFinder().findPath(request);
        assertTrue(path.exists()); assertEquals(6.0,path.totalCost(),1e-8); assertTrue(PathValidator.isValid(request,path));
    }
    @Test void bfsIgnoresCellCostsButDijkstraDoesNot(){
        Grid grid=new Grid(3,5);
        for(int c=1;c<4;c++) grid.setTerrainCost(1,c,8);
        PathRequest request=new PathRequest(grid,new Cell(1,0),new Cell(1,4));
        Path bfs=new BFSPathFinder().findPath(request);
        Path dijkstra=new DijkstraPathFinder().findPath(request);
        assertEquals(5,bfs.length());                                   // straight through the expensive cells
        assertTrue(grid.weightedCostOf(bfs.getCells())>=25.0);
        assertTrue(grid.weightedCostOf(dijkstra.getCells())<grid.weightedCostOf(bfs.getCells()));
    }
    @Test void diagonalMovementUsesShorterGeometricDistance(){
        Grid grid=new Grid(3,3);
        PathRequest request=new PathRequest(grid,new Cell(0,0),new Cell(2,2),MovementRule.EIGHT_DIRECTIONS);
        Path path=new DijkstraPathFinder().findPath(request);
        assertEquals(3,path.length()); assertEquals(2*Math.sqrt(2),path.totalCost(),1e-8);
        assertTrue(PathValidator.isValid(request,path));
    }
    @Test void diagonalCannotCutThroughCorners(){
        Grid grid=new Grid(2,2); grid.setBlocked(0,1,true); grid.setBlocked(1,0,true);
        Path path=new DijkstraPathFinder().findPath(new PathRequest(grid,new Cell(0,0),new Cell(1,1),MovementRule.EIGHT_DIRECTIONS));
        assertFalse(path.exists());
    }
}
