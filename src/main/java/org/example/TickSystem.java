package org.example;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.raylib.Raylib.*;
import static org.example.Main.*;

public class TickSystem {
    public static int SimSpeed = 5000;
    public static int memSimSpeed;
    public static int TPS = SimSpeed;
    public static float delta = 1f/TPS;

    private static float timer;
    static int tickCounter = 0;

    public static List<Cell> newCells = new ArrayList<>();
    public static List<Cell> deadCells = new ArrayList<>();

    public static int mAge = 0;

    public static void Tick(){
        newCells.clear();
        deadCells.clear();

        TPS = SimSpeed;
        if(TPS > 0) {
            timer += GetFrameTime();
            delta = 1f / TPS;

            final double MAX_SIM_TIME_PER_FRAME = 0.05; // 8 миллисекунд

            long frameStartNano = System.nanoTime();
            int ticksExecuted = 0;

            while (timer >= delta) {

                // Проверяем, не превысили ли лимит времени на этот кадр
                long nowNano = System.nanoTime();
                double elapsedMs = (nowNano - frameStartNano) / 1_000_000.0;
                if (elapsedMs > MAX_SIM_TIME_PER_FRAME * 1000) {
                    break; // Хватит на этот кадр, остальное доделаем в следующем
                }

                // Каждые 10 тиков спауним 5 еды в случайных местах (в пределах видимости)
                tickCounter++;
                if (tickCounter >= 10) {
                    tickCounter = 0;
                    Random rand = new Random();
                    for (int i = 0; i < 5; i++) {
                        int x = (rand.nextInt(1000) - 500) / 20 * 20;
                        int y = (rand.nextInt(1000) - 500) / 20 * 20;
                        if (Actions.isPositionFree(x, y)) {
                            Cell food = new Cell(x, y);
                            food.isFood = true;
                            food.energy = 0;
                            cells.add(food);
                        }
                    }
                }

                Main.updateGrid();

                int intermAge = 0;

                for (Cell cell : cells) {
                    if(cell.isFood) continue;
                    int state = cell.getState();
                    int action = cell.chooseAction();
                    int oldEnergy = cell.energy;
                    double reward = 0;
                    int oldLeght = newCells.size();

                    if(Actions.doAction(cell, action)){
                        reward += 1;
                        if (action == Actions.EAT) {
                            reward += 5;   // дополнительная награда за поедание
                        }
                        if (action == Actions.REPRODUCTION) {
                            reward += 5;
                        }
                    }else reward -= 1;

                    cell.energy -= 2;
                    if (cell.energy < 0) cell.energy = 0;
                    if (cell.energy == 0) cell.hp -= 10;

                    //смерть
                    if(cell.hp <= 0){
                        cell.isFood = true;
                        continue;
                    }

                    //регенирация
                    if (cell.energy >= 70) {
                        cell.hp += 5;
                        cell.energy -= 5;
                        reward += 1;
                    }

                    if (cell.energy > 80) reward += 1;
                    else if (cell.energy < 20) reward -= 1;
                    if (cell.hp > 80) reward += 1;
                    else if (cell.hp < 50) reward -= 2;
                    if (oldEnergy < cell.energy) reward += 2;

                    int nextState = cell.getState();
                    cell.update(state, nextState, action, reward);
                    cell.epsilon *= 0.999;
                    cell.age++;

                    if(cell.age > mAge) mAge = cell.age;
                    if(cell.age > intermAge) intermAge = cell.age;
                }
                if(intermAge < mAge) mAge = intermAge;
                timer -= delta;
                nMove += 1;
                ticksExecuted++;
                if(GetFPS() < 5 &&  (IsWindowFocused() || !IsWindowHidden())) SimSpeed = 0;
            }

            cells.removeAll(deadCells);
            cells.addAll(newCells);
        }
    }
}