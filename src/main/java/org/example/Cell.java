package org.example;

import com.raylib.Raylib.*;

import java.util.HashMap;
import java.util.List;
import java.util.Random;

import static org.example.Main.CELL_SIZE;

public class Cell {
    Vector2 position;
    int energy;
    int hp;
    int oldHp;
    String action;
    boolean isFood = false;
    int age;

    public Cell(int x, int y){
        this.position = new Vector2().x(x).y(y);
        this.energy = 100;
        this.hp = 100;
        this.age = 0;
    }

    public HashMap<Integer, double[]> hashMap = new HashMap<>();
    private int numActions = 6;
    private double alpha = 0.1;
    private double gamma = 0.9;
    public double epsilon = 0.3;
    private Random random = new Random();

    public int getNeibors(){
        int neibors = 0;
        int cx = (int) this.position.x() / CELL_SIZE;
        int cy = (int) this.position.y() / CELL_SIZE;

        for(int dx = -1; dx <= 1; dx++){
            for(int dy = -1; dy <= 1; dy++){
                long key = ((long)(cy + dy) << 32) | ((cx + dx) & 0xFFFFFFFFL);
                List<Cell> bucket = Main.grid.get(key);
                if(bucket == null) continue;
        for (Cell cell : bucket){
            if (cell == this) continue;
            int x = (int)cell.position.x() - (int)this.position.x();
            int y = (int)cell.position.y() - (int)this.position.y();
            if (x == 20 && y == 0){neibors |= 1 << 7;}
            else if (x == -20 && y == 0){neibors |= 1 << 6;}
            else if (x == 0 && y == 20){neibors |= 1 << 5;}
            else if (x == 0 && y == -20){neibors |= 1 << 4;}
            else if (x == 20 && y == 20){neibors |= 1 << 3;}
            else if (x == 20 && y == -20){neibors |= 1 << 2;}
            else if (x == -20 && y == -20){neibors |= 1 << 1;}
            else if (x == -20 && y == 20){neibors |= 1;}
        }}}
        return neibors;
    }

    public int getFood(){
        int food = 0;
        int cx = (int) this.position.x() / CELL_SIZE;
        int cy = (int) this.position.y() / CELL_SIZE;

        for(int dx = -1; dx <= 1; dx++){
            for(int dy = -1; dy <= 1; dy++){
                long key = ((long)(cy + dy) << 32) | ((cx + dx) & 0xFFFFFFFFL);
                List<Cell> bucket = Main.grid.get(key);
                if(bucket == null) continue;
                for (Cell cell : bucket){
                    if (cell == this || !cell.isFood) continue;
                    int x = (int)cell.position.x() - (int)this.position.x();
                    int y = (int)cell.position.y() - (int)this.position.y();
                    if (x == 20 && y == 0){food |= 1 << 7;}
                    else if (x == -20 && y == 0){food |= 1 << 6;}
                    else if (x == 0 && y == 20){food |= 1 << 5;}
                    else if (x == 0 && y == -20){food |= 1 << 4;}
                    else if (x == 20 && y == 20){food |= 1 << 3;}
                    else if (x == 20 && y == -20){food |= 1 << 2;}
                    else if (x == -20 && y == -20){food |= 1 << 1;}
                    else if (x == -20 && y == 20){food |= 1;}
                }
            }
        }
        return food;
    }

    public int getState(){
        int state = 0;
        state = (((this.hp << 8) | this.energy) << 8 | this.getNeibors()) << 8 | this.getFood();
        return state;
    }

    public int chooseAction(){
        int state = this.getState();
        double[] qValues = hashMap.computeIfAbsent(state, k -> new double[numActions]);

        if(random.nextDouble() < this.epsilon){
            return random.nextInt(numActions);
        }else {
            int bestAction = 0;
            double bestValue = qValues[0];
            for (int i = 0; i < numActions; i++){
                if (qValues[i] > bestValue){
                bestValue = qValues[i];
                bestAction =i;}
            }
            return bestAction;
        }
    }

    public void update(int state, int nextState, int action, double reward){
        double[] qValues = hashMap.computeIfAbsent(state, k -> new double[numActions]);
        double[] nextQ = hashMap.computeIfAbsent(nextState, k -> new double[numActions]);

        double maxNextQ = nextQ[0];
        for (int i = 1; i < numActions; i++){
            if (nextQ[i] > maxNextQ) maxNextQ = nextQ[i];
        }

        qValues[action] += alpha * (reward + gamma * maxNextQ - qValues[action]);
    }
}
