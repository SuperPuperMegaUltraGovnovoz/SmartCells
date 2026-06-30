package org.example;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Random;

import static com.raylib.Colors.*;
import static com.raylib.Raylib.*;
import static org.example.Actions.isPositionFree;
import static org.example.TickSystem.SimSpeed;
import static org.example.TickSystem.memSimSpeed;

public class Main {

    public static int nMove = 0;
    public static int BCoM = 0;

    public static ArrayList<Cell> cells = new ArrayList<>();

    public static List<HashMap<Integer, double[]>> tablePool = new ArrayList<>();

    public static final int CELL_SIZE = 20;
    public static HashMap<Long, List<Cell>> grid = new HashMap<>();

    public static long gridKey(int x, int y) {
        int cx = x / CELL_SIZE;
        int cy = y / CELL_SIZE;
        return ((long) cy << 32) | (cx & 0xFFFFFFFFL);
    }

    public static void updateGrid() {
        grid.clear();
        for (Cell cell : cells) {
            long key = gridKey((int) cell.position.x(), (int) cell.position.y());
            grid.computeIfAbsent(key, k -> new ArrayList<>()).add(cell);
        }
    }

    static boolean restarting = true;
    static int restarts = 0;

    public static void SpawnInitCells() {
        cells.clear();
        grid.clear();                         // очищаем старую сетку
        int startCount = 500;
        int spawnRadius = 500;
        int maxAttempts = 1000;
        Random rand = new Random();

        for (int i = 0; i < startCount; i++) {
            boolean placed = false;
            for (int attempt = 0; attempt < maxAttempts; attempt++) {
                int x = (rand.nextInt(spawnRadius * 2) - spawnRadius) / 20 * 20;
                int y = (rand.nextInt(spawnRadius * 2) - spawnRadius) / 20 * 20;
                if (isPositionFree(x, y)) {
                    Cell newCell = new Cell(x, y);

                    // Наследуем Q-таблицу из пула, если есть
                    if (!tablePool.isEmpty()) {
                        // shallow copy – ссылка на существующую таблицу
                        newCell.hashMap = tablePool.get(rand.nextInt(tablePool.size()));
                    } else {
                        newCell.hashMap = new HashMap<>();
                    }

                    cells.add(newCell);

                    // Сразу добавляем клетку в сетку, чтобы следующие проверки isPositionFree видели её
                    long key = gridKey(x, y);
                    grid.computeIfAbsent(key, k -> new ArrayList<>()).add(newCell);

                    placed = true;
                    break;
                }
            }
            if (!placed) {
                System.out.println("Не удалось разместить все клетки, размещено " + i);
                break;
            }
        }
    }

    public static void main(String[] args) {
        float screenWidth = 1280, screenHeight = 720;

        Camera2D camera = new Camera2D();
        camera.target(new Vector2().x(0).y(0));
        camera.offset(new Vector2().x(screenWidth / 2).y(screenHeight / 2));
        camera.rotation(0.0f);
        camera.zoom(1.0f);
        SpawnInitCells();

        SetConfigFlags(FLAG_WINDOW_RESIZABLE);
        InitWindow((int) screenWidth, (int) screenHeight, "NotAtomEngineV1");
        SetExitKey(0);
        SetTargetFPS(0);

        boolean paused = false;

        while (!WindowShouldClose()) {
            if (IsWindowResized()) {
                screenWidth = GetScreenWidth();
                screenHeight = GetScreenHeight();
                camera.offset(new Vector2().x(screenWidth / 2).y(screenHeight / 2));
            }

            if (IsMouseButtonDown(MOUSE_BUTTON_MIDDLE)) {
                camera.target(Vector2Add(camera.target(),
                        Vector2Scale(GetMouseDelta(), -1.0f / camera.zoom())));
            }
            float wheel = GetMouseWheelMove();
            camera.zoom(camera.zoom() + wheel * 0.03f);
            if (camera.zoom() <= 0.1f) camera.zoom(0.1f);
            Vector2 mouseWorld = GetScreenToWorld2D(new Vector2().x(GetMouseX()).y(GetMouseY()), camera);

            if (IsKeyDown(KEY_W)) SimSpeed += 1;
            if (IsKeyDown(KEY_S)) SimSpeed -= 1;
            if (IsKeyPressed(KEY_SPACE)) {
                paused = !paused;
                if (paused) { memSimSpeed = SimSpeed; SimSpeed = 0; }
                else SimSpeed = memSimSpeed;
            }

            TickSystem.Tick();

            BeginDrawing();
            ClearBackground(RAYWHITE);
            BeginMode2D(camera);

            Rectangle view = new Rectangle().x((camera.target().x() - screenWidth / 2 / camera.zoom())).y(camera.target().y() - screenHeight / 2 / camera.zoom()).width(screenWidth / camera.zoom()).height(screenHeight / camera.zoom());

            for (Cell cell : cells) {
                if (cell.position.x() + 10 < view.x() || cell.position.x() - 10 > view.x() + view.width() || cell.position.y() + 10 < view.y() || cell.position.y() - 10 > view.y() + view.height())
                    continue;
                DrawCircle((int) cell.position.x(), (int) cell.position.y(), 10, (cell.isFood ? GREEN : VIOLET));
            }
            for (Cell cell : cells) {
                if (mouseWorld.x() <= cell.position.x() + 10 && mouseWorld.x() >= cell.position.x() - 10) {
                    if (mouseWorld.y() <= cell.position.y() + 10 && mouseWorld.y() >= cell.position.y() - 10) {
                        DrawRectangle((int) cell.position.x() + 10, (int) cell.position.y() - 10, 50, 30, ColorAlpha(LIGHTGRAY, 0.95f));
                        DrawText("energy: " + cell.energy, (int) cell.position.x() + 11, (int) cell.position.y() - 5, 10, BLACK);
                        DrawText("hp: " + cell.hp, (int) cell.position.x() + 11, (int) cell.position.y() + 5, 10, BLACK);
                    }
                }
            }

            EndMode2D();
            DrawFPS(10, 10);
            DrawText("SimSpeed: " + SimSpeed, 10, 30, 20, DARKGREEN);
            DrawText("Move: " + nMove, 10, 50, 20, DARKGREEN);
            DrawText("Best CoM: " + BCoM, 10, 70, 20, DARKGREEN);
            int alive = 0;
            for (Cell c : cells) if (!c.isFood) alive++;
            DrawText("Alive: " + alive, 10, 90, 20, DARKGREEN);
            DrawText("Restarts: " + restarts, 10, 110, 20, DARKGREEN);
            DrawText("Max age: " + TickSystem.mAge, 10, 130, 20, DARKGREEN);
            EndDrawing();

            int foodCells = 0;
            for (Cell cell : cells) {
                if (cell.isFood) foodCells += 1;
            }
            // Перезапуск, если все клетки стали едой
            if (cells.size() == foodCells) {
                // Сохраняем Q-таблицы всех текущих клеток в пул
                tablePool.clear();
                for (Cell c : cells) {
                    if (c.hashMap != null) {
                        tablePool.add(c.hashMap);
                    }
                }
                if (nMove > BCoM) BCoM = nMove;
                nMove = 0;
                restarts += 1;
                SpawnInitCells();
            }
        }
    }
}

