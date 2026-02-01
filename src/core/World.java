package core;

import tileengine.TETile;
import tileengine.Tileset;

import java.util.List;

/**
 * Represents the game world containing the dungeon, avatar, and fog of war.
 * Coordinates all game components and handles game state.
 */
public class World {
    // World dimensions (same as WorldGenerator)
    public static final int WIDTH = WorldGenerator.WIDTH;
    public static final int HEIGHT = WorldGenerator.HEIGHT;

    // Core components
    private TETile[][] tiles;
    private Avatar avatar;
    private FogOfWar fogOfWar;
    private WorldGenerator generator;

    // Game state
    private long seed;
    private StringBuilder inputHistory;
    private boolean fogOfWarEnabled;

    /**
     * Creates a new world with the given seed.
     * Generates the dungeon and places the avatar.
     *
     * @param seed Random seed for world generation
     */
    public World(long seed) {
        this(seed, true);
    }

    /**
     * Creates a new world with the given seed.
     *
     * @param seed Random seed for world generation
     * @param enableFog Whether to enable fog of war
     */
    public World(long seed, boolean enableFog) {
        this.seed = seed;
        this.inputHistory = new StringBuilder();
        this.fogOfWarEnabled = enableFog;

        // Generate the world
        this.generator = new WorldGenerator();
        this.tiles = generator.generate(seed);

        // Initialize fog of war
        this.fogOfWar = new FogOfWar(WIDTH, HEIGHT);

        // Place avatar in first room
        placeAvatar();
    }

    /**
     * Places the avatar in the center of the first generated room.
     * Falls back to world center if no rooms were generated.
     */
    private void placeAvatar() {
        List<Room> rooms = generator.getRooms();
        if (rooms != null && !rooms.isEmpty()) {
            Room firstRoom = rooms.get(0);
            avatar = new Avatar(firstRoom.getCenterX(), firstRoom.getCenterY());
        } else {
            // Fallback: place at world center
            avatar = new Avatar(WIDTH / 2, HEIGHT / 2);
        }
        avatar.placeOnTiles(tiles);

        // Update fog of war for initial position
        if (fogOfWarEnabled) {
            fogOfWar.updateVision(avatar.getX(), avatar.getY());
        }
    }

    /**
     * Processes a single input character.
     *
     * @param c The input character
     * @param record Whether to record this input in history
     * @return true if the input caused a state change
     */
    public boolean processInput(char c, boolean record) {
        char lower = Character.toLowerCase(c);

        // Check for movement keys
        if (lower == 'w' || lower == 'a' || lower == 's' || lower == 'd') {
            boolean moved = avatar.moveByKey(lower, tiles);

            if (moved) {
                // Update fog of war after movement
                if (fogOfWarEnabled) {
                    fogOfWar.updateVision(avatar.getX(), avatar.getY());
                }

                // Record input if movement was successful
                if (record) {
                    inputHistory.append(lower);
                }
            }

            return moved;
        }

        return false;
    }

    /**
     * Replays a sequence of inputs (used for loading saved games).
     *
     * @param inputs String of input characters to replay
     */
    public void replayInputs(String inputs) {
        if (inputs == null) {
            return;
        }

        for (char c : inputs.toCharArray()) {
            processInput(c, false);  // Don't re-record during replay
        }

        // After replay, set inputHistory to match
        inputHistory = new StringBuilder(inputs);
    }

    /**
     * Gets the tiles for rendering.
     * If fog of war is enabled, returns the fog-applied view.
     */
    public TETile[][] getTilesForRendering() {
        if (fogOfWarEnabled) {
            return fogOfWar.applyFogOfWar(tiles, avatar.getX(), avatar.getY());
        }
        return tiles;
    }

    /**
     * Gets the actual tiles (without fog of war).
     */
    public TETile[][] getTiles() {
        return tiles;
    }

    /**
     * Gets the tile description at the given position.
     * Used for HUD display.
     */
    public String getTileDescription(int x, int y) {
        if (x < 0 || x >= WIDTH || y < 0 || y >= HEIGHT) {
            return "out of bounds";
        }

        // When fog of war is enabled, only show description for visible tiles
        if (fogOfWarEnabled) {
            if (fogOfWar.isVisible(avatar.getX(), avatar.getY(), x, y, tiles)) {
                return tiles[x][y].description();
            } else if (fogOfWar.isExplored(x, y)) {
                return tiles[x][y].description() + " (remembered)";
            } else {
                return "unknown";
            }
        }

        return tiles[x][y].description();
    }

    /**
     * Saves the current game state.
     */
    public void save() {
        String exploredData = fogOfWarEnabled ? fogOfWar.serializeExplored() : "";
        GameState.save(seed, inputHistory.toString(), exploredData);
    }

    /**
     * Loads a saved game.
     * @return A new World instance with the loaded state, or null if no save exists
     */
    public static World loadSavedGame() {
        GameState state = GameState.load();
        if (state == null) {
            return null;
        }

        // Create world with saved seed
        World world = new World(state.getSeed());

        // Replay inputs to restore position
        world.replayInputs(state.getInputHistory());

        // Restore fog of war explored state
        if (state.getExploredData() != null && !state.getExploredData().isEmpty()) {
            world.fogOfWar.deserializeExplored(state.getExploredData());
        }

        return world;
    }

    // Getters
    public long getSeed() {
        return seed;
    }

    public int getAvatarX() {
        return avatar.getX();
    }

    public int getAvatarY() {
        return avatar.getY();
    }

    public String getInputHistory() {
        return inputHistory.toString();
    }

    public boolean isFogOfWarEnabled() {
        return fogOfWarEnabled;
    }

    public void setFogOfWarEnabled(boolean enabled) {
        this.fogOfWarEnabled = enabled;
    }

    /**
     * Toggles fog of war on/off.
     */
    public void toggleFogOfWar() {
        fogOfWarEnabled = !fogOfWarEnabled;
    }

    /**
     * Gets the FogOfWar instance (for minimap rendering).
     */
    public FogOfWar getFogOfWar() {
        return fogOfWar;
    }

    /**
     * Generates a new random seed based on current time.
     * Used for "New World" feature.
     */
    public static long generateRandomSeed() {
        return System.currentTimeMillis();
    }
}
