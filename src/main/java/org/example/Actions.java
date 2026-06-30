package org.example;

import java.util.List;

public class Actions {
    public static final int MOVE_UP    = 0;
    public static final int MOVE_DOWN  = 1;
    public static final int MOVE_LEFT  = 2;
    public static final int MOVE_RIGHT = 3;
    public static final int EAT = 4;
    public static final int REPRODUCTION = 5;

    public static boolean doAction(Cell cell, int action) {
        switch (action) {
            case MOVE_UP: if(isPositionFree((int)cell.position.x(), (int)cell.position.y() - 20)) {
                cell.position.y(cell.position.y() - 20);
                return true;
            }
                return false;
            case MOVE_DOWN: if(isPositionFree((int)cell.position.x(), (int)cell.position.y() + 20)) {
                cell.position.y(cell.position.y() + 20);
                return true;
            } return false;
            case MOVE_LEFT: if(isPositionFree((int)cell.position.x() - 20, (int)cell.position.y())) {
                cell.position.x(cell.position.x() - 20);
                return true;
            } return false;
            case MOVE_RIGHT: if(isPositionFree((int)cell.position.x() + 20, (int)cell.position.y())) {
                cell.position.x(cell.position.x() + 20);
                return true;
            } return false;

            case EAT: if(eatFood(cell)){return true;} return false;

            case REPRODUCTION: if(cell.energy > 70 && isPositionFree((int)cell.position.x(), (int)cell.position.y() + 20)){
                Cell child = new Cell((int)cell.position.x(), (int)cell.position.y() + 20);
                child.hashMap = cell.hashMap;
                child.energy = 30;
                TickSystem.newCells.add(child);
                cell.energy -= 30;
                return true;
            }else{
                cell.energy -= 10;
                return false;
            }

            default: return false;
        }
    }

    public static boolean isPositionFree(int x, int y) {
        long key = Main.gridKey(x, y);
        List<Cell> bucket = Main.grid.get(key);
        if (bucket == null) return true;
        for (Cell c : bucket) {
            if ((int)c.position.x() == x && (int)c.position.y() == y) {
                return false; // уже занято
            }
        }
        return true;
    }

    private static boolean eatFood(Cell eater) {
        int ex = (int)eater.position.x();
        int ey = (int)eater.position.y();

        int[][] dirs = {{0,-20}, {0,20}, {-20,0}, {20,0}, {20,-20}, {20,20}, {-20,-20}, {-20,20}};
        for (int[] d : dirs) {
            int tx = ex + d[0], ty = ey + d[1];
            long key = Main.gridKey(tx, ty);
            List<Cell> bucket = Main.grid.get(key);
            if (bucket == null) continue;
            for (Cell c : bucket) {
                if (c.isFood && (int)c.position.x() == tx && (int)c.position.y() == ty) {
                    eater.energy += 60;
                    TickSystem.deadCells.add(c);
                    return true;
                }
            }
        }
        return false;
    }
}