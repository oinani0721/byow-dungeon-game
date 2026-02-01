package core;

/**
 * Represents a rectangular room in the dungeon.
 * Stores position, dimensions, and provides overlap detection.
 */
public class Room {
    private int x;          // Left-bottom corner x coordinate
    private int y;          // Left-bottom corner y coordinate
    private int width;      // Room width
    private int height;     // Room height
    private int centerX;    // Center x coordinate
    private int centerY;    // Center y coordinate

    /**
     * Creates a new room with the given position and dimensions.
     * @param x Left-bottom corner x coordinate
     * @param y Left-bottom corner y coordinate
     * @param width Room width (must be positive)
     * @param height Room height (must be positive)
     */
    public Room(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.centerX = x + width / 2;
        this.centerY = y + height / 2;
    }

    /**
     * Checks if this room overlaps with another room.
     * @param other The other room to check against
     * @param buffer Extra spacing required between rooms (for walls)
     * @return true if rooms overlap (including buffer zone)
     */
    public boolean overlaps(Room other, int buffer) {
        // Check if there's no overlap in any direction
        boolean noOverlapX = this.x + this.width + buffer <= other.x
                || other.x + other.width + buffer <= this.x;
        boolean noOverlapY = this.y + this.height + buffer <= other.y
                || other.y + other.height + buffer <= this.y;

        // Rooms overlap if there's overlap in BOTH x and y directions
        return !(noOverlapX || noOverlapY);
    }

    /**
     * Calculates the Euclidean distance between this room's center and another room's center.
     * @param other The other room
     * @return The distance between room centers
     */
    public double distanceTo(Room other) {
        int dx = this.centerX - other.centerX;
        int dy = this.centerY - other.centerY;
        return Math.sqrt(dx * dx + dy * dy);
    }

    // Getters
    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getCenterX() {
        return centerX;
    }

    public int getCenterY() {
        return centerY;
    }

    /**
     * Returns the rightmost x coordinate of the room (exclusive).
     */
    public int getMaxX() {
        return x + width;
    }

    /**
     * Returns the topmost y coordinate of the room (exclusive).
     */
    public int getMaxY() {
        return y + height;
    }

    @Override
    public String toString() {
        return String.format("Room[(%d,%d) %dx%d center=(%d,%d)]",
                x, y, width, height, centerX, centerY);
    }
}
