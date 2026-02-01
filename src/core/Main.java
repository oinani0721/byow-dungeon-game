package core;

import edu.princeton.cs.algs4.StdDraw;
import tileengine.TERenderer;
import tileengine.TETile;

import java.awt.Color;
import java.awt.Font;

/**
 * Main entry point for BYOW (Build Your Own World).
 * Handles menu display, input processing, game loop, and rendering.
 */
public class Main {
    // Window dimensions (world + HUD space)
    private static final int WINDOW_WIDTH = World.WIDTH;
    private static final int WINDOW_HEIGHT = World.HEIGHT + 2;  // Extra 2 rows for HUD

    // Fonts
    private static final Font TITLE_FONT = new Font("Monaco", Font.BOLD, 40);
    private static final Font MENU_FONT = new Font("Monaco", Font.PLAIN, 24);
    private static final Font SEED_FONT = new Font("Monaco", Font.PLAIN, 20);
    private static final Font HUD_FONT = new Font("Monaco", Font.PLAIN, 14);

    private TERenderer ter;
    private World world;
    private Minimap minimap;
    private boolean gameRunning;
    private boolean colonPressed;  // For :Q detection
    private boolean minimapEnabled = true;  // Minimap toggle

    public static void main(String[] args) {
        Main game = new Main();
        game.run();
    }

    /**
     * Main entry point - starts the game.
     */
    public void run() {
        ter = new TERenderer();
        ter.initialize(WINDOW_WIDTH, WINDOW_HEIGHT);

        showMainMenu();
    }

    // ==================== MENU SCREENS ====================

    /**
     * Displays the main menu and waits for user input.
     */
    private void showMainMenu() {
        while (true) {
            // Clear and draw menu
            StdDraw.clear(Color.BLACK);
            StdDraw.setPenColor(Color.WHITE);

            // Title
            StdDraw.setFont(TITLE_FONT);
            StdDraw.text(WINDOW_WIDTH / 2.0, WINDOW_HEIGHT * 0.75, "CS61B: BYOW");

            // Subtitle
            StdDraw.setFont(SEED_FONT);
            StdDraw.setPenColor(Color.GRAY);
            StdDraw.text(WINDOW_WIDTH / 2.0, WINDOW_HEIGHT * 0.65, "Build Your Own World");

            // Menu options
            StdDraw.setFont(MENU_FONT);
            StdDraw.setPenColor(Color.WHITE);
            StdDraw.text(WINDOW_WIDTH / 2.0, WINDOW_HEIGHT * 0.45, "New Game (N)");
            StdDraw.text(WINDOW_WIDTH / 2.0, WINDOW_HEIGHT * 0.38, "Load Game (L)");
            StdDraw.text(WINDOW_WIDTH / 2.0, WINDOW_HEIGHT * 0.31, "Quit (Q)");

            // Show save indicator if save exists
            if (GameState.saveExists()) {
                StdDraw.setFont(HUD_FONT);
                StdDraw.setPenColor(Color.GREEN);
                StdDraw.text(WINDOW_WIDTH / 2.0, WINDOW_HEIGHT * 0.2, "[Save file found]");
            }

            StdDraw.show();

            // Process input
            if (StdDraw.hasNextKeyTyped()) {
                char c = Character.toLowerCase(StdDraw.nextKeyTyped());
                switch (c) {
                    case 'n':
                        enterSeed();
                        return;
                    case 'l':
                        if (loadGame()) {
                            return;
                        }
                        break;
                    case 'q':
                        System.exit(0);
                        break;
                    default:
                        break;
                }
            }

            // Small delay to prevent excessive CPU usage
            StdDraw.pause(50);
        }
    }

    /**
     * Displays the seed entry screen.
     */
    private void enterSeed() {
        StringBuilder seedBuilder = new StringBuilder();

        while (true) {
            // Clear and draw seed entry screen
            StdDraw.clear(Color.BLACK);
            StdDraw.setPenColor(Color.WHITE);

            // Title
            StdDraw.setFont(MENU_FONT);
            StdDraw.text(WINDOW_WIDTH / 2.0, WINDOW_HEIGHT * 0.65, "Enter Seed:");

            // Seed display
            StdDraw.setFont(SEED_FONT);
            String seedDisplay = seedBuilder.length() > 0 ? seedBuilder.toString() : "_";
            StdDraw.text(WINDOW_WIDTH / 2.0, WINDOW_HEIGHT * 0.5, seedDisplay);

            // Instructions
            StdDraw.setFont(HUD_FONT);
            StdDraw.setPenColor(Color.GRAY);
            StdDraw.text(WINDOW_WIDTH / 2.0, WINDOW_HEIGHT * 0.35, "Type numbers, press S to start");
            StdDraw.text(WINDOW_WIDTH / 2.0, WINDOW_HEIGHT * 0.30, "Press Backspace to delete");

            StdDraw.show();

            // Process input
            if (StdDraw.hasNextKeyTyped()) {
                char c = StdDraw.nextKeyTyped();

                if (Character.toLowerCase(c) == 's' && seedBuilder.length() > 0) {
                    // Start game with entered seed
                    try {
                        long seed = Long.parseLong(seedBuilder.toString());
                        startNewGame(seed);
                        return;
                    } catch (NumberFormatException e) {
                        // Invalid seed, clear and try again
                        seedBuilder.setLength(0);
                    }
                } else if (Character.isDigit(c)) {
                    // Add digit to seed (limit to 18 digits to stay within long range)
                    if (seedBuilder.length() < 18) {
                        seedBuilder.append(c);
                    }
                } else if (c == '\b' || c == 127) {
                    // Backspace - delete last digit
                    if (seedBuilder.length() > 0) {
                        seedBuilder.setLength(seedBuilder.length() - 1);
                    }
                }
            }

            StdDraw.pause(50);
        }
    }

    // ==================== GAME CONTROL ====================

    /**
     * Starts a new game with the given seed.
     */
    private void startNewGame(long seed) {
        world = new World(seed);
        minimap = new Minimap(World.WIDTH, World.HEIGHT, WINDOW_WIDTH, WINDOW_HEIGHT);
        gameRunning = true;
        colonPressed = false;
        runGameLoop();
    }

    /**
     * Loads a saved game.
     * @return true if load was successful
     */
    private boolean loadGame() {
        World loadedWorld = World.loadSavedGame();
        if (loadedWorld != null) {
            world = loadedWorld;
            minimap = new Minimap(World.WIDTH, World.HEIGHT, WINDOW_WIDTH, WINDOW_HEIGHT);
            gameRunning = true;
            colonPressed = false;
            runGameLoop();
            return true;
        }

        // Show error message briefly
        StdDraw.clear(Color.BLACK);
        StdDraw.setFont(MENU_FONT);
        StdDraw.setPenColor(Color.RED);
        StdDraw.text(WINDOW_WIDTH / 2.0, WINDOW_HEIGHT / 2.0, "No save file found!");
        StdDraw.show();
        StdDraw.pause(1500);

        return false;
    }

    /**
     * Saves the game and exits.
     */
    private void saveAndQuit() {
        world.save();

        // Show save confirmation briefly
        StdDraw.clear(Color.BLACK);
        StdDraw.setFont(MENU_FONT);
        StdDraw.setPenColor(Color.GREEN);
        StdDraw.text(WINDOW_WIDTH / 2.0, WINDOW_HEIGHT / 2.0, "Game Saved!");
        StdDraw.show();
        StdDraw.pause(500);

        System.exit(0);
    }

    // ==================== GAME LOOP ====================

    /**
     * Main game loop - processes input and renders.
     */
    private void runGameLoop() {
        while (gameRunning) {
            // Process all pending input
            while (StdDraw.hasNextKeyTyped()) {
                char c = StdDraw.nextKeyTyped();
                processGameInput(c);
            }

            // Render the game
            renderGame();

            // Small delay to prevent excessive CPU usage
            StdDraw.pause(16);  // ~60 FPS
        }
    }

    /**
     * Processes a single game input character.
     */
    private void processGameInput(char c) {
        // Handle :Q save and quit
        if (c == ':') {
            colonPressed = true;
            return;
        }

        if (colonPressed) {
            char lower = Character.toLowerCase(c);
            if (lower == 'q') {
                saveAndQuit();
                return;
            }
            // Reset if not followed by Q
            colonPressed = false;
        }

        char lower = Character.toLowerCase(c);

        // Handle movement (WASD)
        if (lower == 'w' || lower == 'a' || lower == 's' || lower == 'd') {
            world.processInput(lower, true);  // Record movement
        }

        // Toggle fog of war (F key)
        if (lower == 'f') {
            world.toggleFogOfWar();
        }

        // Toggle minimap (M key)
        if (lower == 'm') {
            minimapEnabled = !minimapEnabled;
        }

        // New World (R key) - Secondary Ambition Feature
        if (lower == 'r') {
            generateNewWorld();
        }
    }

    /**
     * Generates a new random world (Secondary Ambition Feature: New World).
     */
    private void generateNewWorld() {
        long newSeed = World.generateRandomSeed();
        world = new World(newSeed);
        minimap = new Minimap(World.WIDTH, World.HEIGHT, WINDOW_WIDTH, WINDOW_HEIGHT);
    }

    // ==================== RENDERING ====================

    /**
     * Renders the game world and HUD.
     */
    private void renderGame() {
        // Clear canvas
        StdDraw.clear(Color.BLACK);

        // Get mouse position in tile coordinates
        int mouseX = (int) StdDraw.mouseX();
        int mouseY = (int) StdDraw.mouseY();

        // Draw tiles (with fog of war if enabled)
        TETile[][] renderTiles = world.getTilesForRendering();
        ter.drawTiles(renderTiles);

        // Draw minimap (Secondary Ambition Feature)
        if (minimapEnabled && minimap != null) {
            minimap.render(world.getTiles(), world.getAvatarX(), world.getAvatarY(),
                    world.getFogOfWar(), world.isFogOfWarEnabled());
        }

        // Draw HUD
        drawHUD(mouseX, mouseY);

        // Show frame
        StdDraw.show();
    }

    /**
     * Draws the HUD at the top of the screen.
     */
    private void drawHUD(int mouseX, int mouseY) {
        // HUD background
        double hudY = WINDOW_HEIGHT - 1;
        StdDraw.setPenColor(Color.BLACK);
        StdDraw.filledRectangle(WINDOW_WIDTH / 2.0, hudY, WINDOW_WIDTH / 2.0, 1.0);

        // Set HUD font
        StdDraw.setFont(HUD_FONT);
        StdDraw.setPenColor(Color.WHITE);

        // Tile description (left side)
        String tileDesc = "unknown";
        if (mouseX >= 0 && mouseX < World.WIDTH && mouseY >= 0 && mouseY < World.HEIGHT) {
            tileDesc = world.getTileDescription(mouseX, mouseY);
        }
        StdDraw.textLeft(1, hudY, "Tile: " + tileDesc);

        // Avatar position (center)
        String posInfo = String.format("Position: (%d, %d)", world.getAvatarX(), world.getAvatarY());
        StdDraw.text(WINDOW_WIDTH / 2.0, hudY, posInfo);

        // Controls hint (right side)
        String fogStatus = world.isFogOfWarEnabled() ? "ON" : "OFF";
        String mapStatus = minimapEnabled ? "ON" : "OFF";
        StdDraw.textRight(WINDOW_WIDTH - 1, hudY, "F:Fog(" + fogStatus + ") M:Map(" + mapStatus + ") R:New | :Q save");

        // Colon indicator (show when : is pressed)
        if (colonPressed) {
            StdDraw.setPenColor(Color.YELLOW);
            StdDraw.text(WINDOW_WIDTH / 2.0, hudY - 1, "Press Q to save and quit...");
        }

        // Reset font for next render
        ter.resetFont();
    }
}
