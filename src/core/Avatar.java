package core;

import tileengine.TETile;
import tileengine.Tileset;

/**
 * Represents the player avatar in the dungeon.
 * Handles position tracking and movement with collision detection.
 */
public class Avatar {
    private int x;
    private int y;
    private TETile previousTile;  // The tile that was under the avatar

    /**
     * Creates an avatar at the specified position.
     * @param x Starting x coordinate
     * @param y Starting y coordinate
     */
    public Avatar(int x, int y) {
        this.x = x;
        this.y = y;
        this.previousTile = Tileset.FLOOR;  // Avatar always starts on floor
    }

    /**
     * Places the avatar on the tile grid at its current position.
     * @param tiles The world tile array
     */
    public void placeOnTiles(TETile[][] tiles) {
        tiles[x][y] = Tileset.AVATAR;
    }

    /**
     * Attempts to move the avatar in the specified direction.
     * Movement fails if the target tile is not walkable (e.g., wall).
     *
     * @param dx X direction (-1 left, 0 none, +1 right)
     * @param dy Y direction (-1 down, 0 none, +1 up)
     * @param tiles The world tile array
     * @return true if movement was successful
     */
    public boolean move(int dx, int dy, TETile[][] tiles) {
        int newX = x + dx;
        int newY = y + dy;

        // Check bounds
        if (!isValidPosition(newX, newY, tiles)) {
            return false;
        }

        // Check if target tile is walkable
        TETile targetTile = tiles[newX][newY];
        if (!isWalkable(targetTile)) {
            return false;
        }

        // Restore previous tile at old position
        tiles[x][y] = previousTile;

        // Move to new position
        previousTile = tiles[newX][newY];
        x = newX;
        y = newY;
        tiles[x][y] = Tileset.AVATAR;

        return true;
    }

    /**
     * Moves the avatar based on WASD input.
     * @param direction Character representing direction ('w', 'a', 's', 'd')
     * @param tiles The world tile array
     * @return true if movement was successful
     */
    public boolean moveByKey(char direction, TETile[][] tiles) {
        switch (Character.toLowerCase(direction)) {
            case 'w':
                return move(0, 1, tiles);   // Up
            case 'a':
                return move(-1, 0, tiles);  // Left
            case 's':
                return move(0, -1, tiles);  // Down
            case 'd':
                return move(1, 0, tiles);   // Right
            default:
                return false;
        }
    }

    /**
     * Checks if a position is within world bounds.
     */
    private boolean isValidPosition(int px, int py, TETile[][] tiles) {
        return px >= 0 && px < tiles.length && py >= 0 && py < tiles[0].length;
    }

    /**
     * Checks if a tile can be walked on.
     * Currently only FLOOR tiles are walkable.
     */
    private boolean isWalkable(TETile tile) {
        // Can walk on floor, unlocked doors, etc.
        return tile.equals(Tileset.FLOOR)
                || tile.equals(Tileset.UNLOCKED_DOOR)
                || tile.equals(Tileset.GRASS);
    }

    // Getters
    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    /**
     * Sets the avatar position directly (used for save/load).
     */
    public void setPosition(int newX, int newY, TETile[][] tiles) {
        // Restore old position
        if (tiles != null && isValidPosition(x, y, tiles)) {
            tiles[x][y] = previousTile;
        }

        // Update position
        x = newX;
        y = newY;

        // Set new position
        if (tiles != null && isValidPosition(x, y, tiles)) {
            previousTile = tiles[x][y];
            tiles[x][y] = Tileset.AVATAR;
        }
    }

    @Override
    public String toString() {
        return String.format("Avatar[%d, %d]", x, y);
    }
}
