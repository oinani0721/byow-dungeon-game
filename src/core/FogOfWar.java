package core;

import tileengine.TETile;
import tileengine.Tileset;

import java.awt.Color;

/**
 * Implements fog of war (field of view) system for the dungeon.
 * Tracks explored areas and calculates visibility based on avatar position.
 */
public class FogOfWar {
    // Vision radius - tiles within this distance are visible
    public static final int VISION_RADIUS = 5;

    private int width;
    private int height;
    private boolean[][] explored;  // Tracks which tiles have been explored

    // Darkened tile versions for explored but not visible areas
    private static final TETile DARK_FLOOR = new TETile('·',
            new Color(60, 80, 60), Color.black, "floor (dark)", 102);
    private static final TETile DARK_WALL = new TETile('#',
            new Color(100, 60, 60), new Color(30, 30, 30), "wall (dark)", 101);

    /**
     * Creates a new fog of war system for the given world dimensions.
     */
    public FogOfWar(int width, int height) {
        this.width = width;
        this.height = height;
        this.explored = new boolean[width][height];
    }

    /**
     * Updates the visibility based on avatar position.
     * Marks all tiles within VISION_RADIUS AND with clear line of sight as explored.
     *
     * @param avatarX Avatar's x position
     * @param avatarY Avatar's y position
     * @param tiles The world tiles (needed for wall detection)
     */
    public void updateVision(int avatarX, int avatarY, TETile[][] tiles) {
        // Mark all tiles within vision radius AND with clear line of sight as explored
        for (int x = avatarX - VISION_RADIUS; x <= avatarX + VISION_RADIUS; x++) {
            for (int y = avatarY - VISION_RADIUS; y <= avatarY + VISION_RADIUS; y++) {
                if (isValidPosition(x, y) && isVisible(avatarX, avatarY, x, y, tiles)) {
                    explored[x][y] = true;
                }
            }
        }
    }

    /**
     * Updates the visibility based on avatar position (without wall checking).
     * Used for backward compatibility.
     */
    public void updateVision(int avatarX, int avatarY) {
        // Mark all tiles within vision radius as explored
        for (int x = avatarX - VISION_RADIUS; x <= avatarX + VISION_RADIUS; x++) {
            for (int y = avatarY - VISION_RADIUS; y <= avatarY + VISION_RADIUS; y++) {
                if (isValidPosition(x, y) && isInVisionRadius(avatarX, avatarY, x, y)) {
                    explored[x][y] = true;
                }
            }
        }
    }

    /**
     * Checks if a tile is currently visible (within vision radius of avatar).
     * A tile is visible if it's within radius AND has clear line of sight.
     *
     * @param avatarX Avatar's x position
     * @param avatarY Avatar's y position
     * @param tileX Target tile x position
     * @param tileY Target tile y position
     * @param tiles The world tiles (needed for wall detection)
     * @return true if tile is visible
     */
    public boolean isVisible(int avatarX, int avatarY, int tileX, int tileY, TETile[][] tiles) {
        // First check if within vision radius
        if (!isInVisionRadius(avatarX, avatarY, tileX, tileY)) {
            return false;
        }

        // Then check if line of sight is clear (not blocked by walls)
        return hasLineOfSight(avatarX, avatarY, tileX, tileY, tiles);
    }

    /**
     * Checks if a tile is currently visible (without wall checking).
     * Used for backward compatibility.
     */
    public boolean isVisible(int avatarX, int avatarY, int tileX, int tileY) {
        return isInVisionRadius(avatarX, avatarY, tileX, tileY);
    }

    /**
     * Checks if a tile has been explored at any point.
     */
    public boolean isExplored(int x, int y) {
        if (!isValidPosition(x, y)) {
            return false;
        }
        return explored[x][y];
    }

    /**
     * Calculates if a position is within the vision radius of the avatar.
     * Uses Euclidean distance (circular field of view).
     */
    private boolean isInVisionRadius(int avatarX, int avatarY, int x, int y) {
        int dx = x - avatarX;
        int dy = y - avatarY;
        double distance = Math.sqrt(dx * dx + dy * dy);
        return distance <= VISION_RADIUS;
    }

    /**
     * Checks if there is a clear line of sight from (x1, y1) to (x2, y2).
     * Uses Bresenham's line algorithm to trace the path.
     * Returns false if any wall blocks the view.
     *
     * @param x1 Starting x position (avatar)
     * @param y1 Starting y position (avatar)
     * @param x2 Target x position
     * @param y2 Target y position
     * @param tiles The world tiles to check for walls
     * @return true if line of sight is clear, false if blocked by wall
     */
    private boolean hasLineOfSight(int x1, int y1, int x2, int y2, TETile[][] tiles) {
        int dx = Math.abs(x2 - x1);
        int dy = Math.abs(y2 - y1);
        int sx = x1 < x2 ? 1 : -1;
        int sy = y1 < y2 ? 1 : -1;
        int err = dx - dy;

        int x = x1;
        int y = y1;

        while (x != x2 || y != y2) {
            int e2 = 2 * err;
            if (e2 > -dy) {
                err -= dy;
                x += sx;
            }
            if (e2 < dx) {
                err += dx;
                y += sy;
            }

            // Check if we've reached the target
            if (x == x2 && y == y2) {
                break;
            }

            // Check if current position is a wall (blocks vision)
            if (isValidPosition(x, y) && tiles[x][y].equals(Tileset.WALL)) {
                return false;  // Vision blocked by wall
            }
        }

        return true;  // Clear line of sight
    }

    /**
     * Creates a view of the world with fog of war applied.
     * Returns a new tile array that can be rendered.
     *
     * @param originalTiles The actual world tiles
     * @param avatarX Avatar's x position
     * @param avatarY Avatar's y position
     * @return A copy of tiles with fog of war applied
     */
    public TETile[][] applyFogOfWar(TETile[][] originalTiles, int avatarX, int avatarY) {
        // First update vision to mark newly visible tiles as explored (with wall checking)
        updateVision(avatarX, avatarY, originalTiles);

        TETile[][] visibleTiles = new TETile[width][height];

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (isVisible(avatarX, avatarY, x, y, originalTiles)) {
                    // Fully visible - show original tile
                    visibleTiles[x][y] = originalTiles[x][y];
                } else if (isExplored(x, y)) {
                    // Explored but not visible - show darkened version
                    visibleTiles[x][y] = getDarkenedTile(originalTiles[x][y]);
                } else {
                    // Unexplored - show nothing
                    visibleTiles[x][y] = Tileset.NOTHING;
                }
            }
        }

        return visibleTiles;
    }

    /**
     * Returns a darkened version of a tile for explored but not visible areas.
     */
    private TETile getDarkenedTile(TETile tile) {
        if (tile.equals(Tileset.FLOOR)) {
            return DARK_FLOOR;
        } else if (tile.equals(Tileset.WALL)) {
            return DARK_WALL;
        } else if (tile.equals(Tileset.AVATAR)) {
            return DARK_FLOOR;  // If avatar was here, show dark floor
        } else {
            // For other tiles, just show NOTHING or create dark version
            return Tileset.NOTHING;
        }
    }

    /**
     * Checks if position is within world bounds.
     */
    private boolean isValidPosition(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    /**
     * Resets all exploration data.
     */
    public void reset() {
        explored = new boolean[width][height];
    }

    /**
     * Gets the explored state as a serializable string.
     * Format: "1" for explored, "0" for unexplored, row by row.
     */
    public String serializeExplored() {
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                sb.append(explored[x][y] ? '1' : '0');
            }
        }
        return sb.toString();
    }

    /**
     * Restores explored state from serialized string.
     */
    public void deserializeExplored(String data) {
        if (data == null || data.length() != width * height) {
            return;
        }

        int index = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                explored[x][y] = data.charAt(index) == '1';
                index++;
            }
        }
    }
}
