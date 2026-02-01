package core;

import tileengine.TETile;
import tileengine.Tileset;
import utils.RandomUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Generates a random dungeon world with rooms and hallways.
 * Uses a random room placement algorithm with Prim-like hallway connections.
 */
public class WorldGenerator {
    // World dimensions
    public static final int WIDTH = 80;
    public static final int HEIGHT = 40;

    // Room generation parameters
    private static final int MIN_ROOMS = 20;
    private static final int MAX_ROOMS = 35;
    private static final int MIN_ROOM_WIDTH = 4;
    private static final int MAX_ROOM_WIDTH = 12;
    private static final int MIN_ROOM_HEIGHT = 4;
    private static final int MAX_ROOM_HEIGHT = 10;
    private static final int ROOM_BUFFER = 2;  // Minimum space between rooms (for walls)
    private static final int MAX_ATTEMPTS = 500;  // Max attempts to place rooms

    private TETile[][] tiles;
    private Random random;
    private List<Room> rooms;

    /**
     * Generates a new world with the given seed.
     * Same seed always produces the same world (deterministic).
     *
     * @param seed The random seed for world generation
     * @return The generated tile array
     */
    public TETile[][] generate(long seed) {
        this.random = new Random(seed);
        this.tiles = new TETile[WIDTH][HEIGHT];
        this.rooms = new ArrayList<>();

        // Step 1: Initialize with NOTHING tiles
        initializeWorld();

        // Step 2: Generate rooms
        generateRooms();

        // Step 3: Connect rooms with hallways
        generateHallways();

        // Step 4: Add walls around floor tiles
        addWalls();

        return tiles;
    }

    /**
     * Returns the list of generated rooms.
     * Useful for placing avatar in first room.
     */
    public List<Room> getRooms() {
        return rooms;
    }

    /**
     * Fills the entire world with NOTHING tiles.
     */
    private void initializeWorld() {
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                tiles[x][y] = Tileset.NOTHING;
            }
        }
    }

    /**
     * Generates random rooms in the world.
     * Uses rejection sampling: try random positions until enough rooms are placed.
     */
    private void generateRooms() {
        int targetRooms = MIN_ROOMS + RandomUtils.uniform(random, MAX_ROOMS - MIN_ROOMS + 1);
        int attempts = 0;

        while (rooms.size() < targetRooms && attempts < MAX_ATTEMPTS) {
            attempts++;

            // Generate random room dimensions
            int roomWidth = RandomUtils.uniform(random, MIN_ROOM_WIDTH, MAX_ROOM_WIDTH + 1);
            int roomHeight = RandomUtils.uniform(random, MIN_ROOM_HEIGHT, MAX_ROOM_HEIGHT + 1);

            // Generate random position (leave 1-tile border from world edges)
            int roomX = RandomUtils.uniform(random, 1, WIDTH - roomWidth - 1);
            int roomY = RandomUtils.uniform(random, 1, HEIGHT - roomHeight - 1);

            Room newRoom = new Room(roomX, roomY, roomWidth, roomHeight);

            // Check for overlaps with existing rooms
            boolean overlaps = false;
            for (Room existing : rooms) {
                if (newRoom.overlaps(existing, ROOM_BUFFER)) {
                    overlaps = true;
                    break;
                }
            }

            // Add room if no overlap
            if (!overlaps) {
                rooms.add(newRoom);
                carveRoom(newRoom);
            }
        }
    }

    /**
     * Carves out a room by filling it with FLOOR tiles.
     */
    private void carveRoom(Room room) {
        for (int x = room.getX(); x < room.getMaxX(); x++) {
            for (int y = room.getY(); y < room.getMaxY(); y++) {
                tiles[x][y] = Tileset.FLOOR;
            }
        }
    }

    /**
     * Connects all rooms using a Prim-like algorithm.
     * Ensures all rooms are reachable from each other.
     */
    private void generateHallways() {
        if (rooms.isEmpty()) {
            return;
        }

        List<Room> connected = new ArrayList<>();
        List<Room> unconnected = new ArrayList<>(rooms);

        // Start with the first room
        connected.add(unconnected.remove(0));

        // Prim's algorithm: always connect the nearest unconnected room
        while (!unconnected.isEmpty()) {
            Room nearestConnected = null;
            Room nearestUnconnected = null;
            double minDistance = Double.MAX_VALUE;

            // Find the closest pair of (connected, unconnected) rooms
            for (Room c : connected) {
                for (Room u : unconnected) {
                    double dist = c.distanceTo(u);
                    if (dist < minDistance) {
                        minDistance = dist;
                        nearestConnected = c;
                        nearestUnconnected = u;
                    }
                }
            }

            // Create hallway between the nearest pair
            if (nearestConnected != null && nearestUnconnected != null) {
                createLHallway(nearestConnected, nearestUnconnected);
                connected.add(nearestUnconnected);
                unconnected.remove(nearestUnconnected);
            }
        }
    }

    /**
     * Creates an L-shaped hallway between two rooms.
     * Randomly chooses to go horizontal-then-vertical or vertical-then-horizontal.
     */
    private void createLHallway(Room from, Room to) {
        int x1 = from.getCenterX();
        int y1 = from.getCenterY();
        int x2 = to.getCenterX();
        int y2 = to.getCenterY();

        // Randomly choose direction: horizontal first or vertical first
        if (RandomUtils.bernoulli(random)) {
            // Horizontal then vertical
            carveHorizontalTunnel(x1, x2, y1);
            carveVerticalTunnel(y1, y2, x2);
        } else {
            // Vertical then horizontal
            carveVerticalTunnel(y1, y2, x1);
            carveHorizontalTunnel(x1, x2, y2);
        }
    }

    /**
     * Carves a horizontal tunnel of FLOOR tiles.
     */
    private void carveHorizontalTunnel(int x1, int x2, int y) {
        int minX = Math.min(x1, x2);
        int maxX = Math.max(x1, x2);

        for (int x = minX; x <= maxX; x++) {
            if (isValidPosition(x, y)) {
                tiles[x][y] = Tileset.FLOOR;
            }
        }
    }

    /**
     * Carves a vertical tunnel of FLOOR tiles.
     */
    private void carveVerticalTunnel(int y1, int y2, int x) {
        int minY = Math.min(y1, y2);
        int maxY = Math.max(y1, y2);

        for (int y = minY; y <= maxY; y++) {
            if (isValidPosition(x, y)) {
                tiles[x][y] = Tileset.FLOOR;
            }
        }
    }

    /**
     * Adds walls around all floor tiles.
     * Checks all 8 directions around each floor tile.
     */
    private void addWalls() {
        // Create a copy to avoid modifying while iterating
        TETile[][] copy = TETile.copyOf(tiles);

        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                if (copy[x][y].equals(Tileset.FLOOR)) {
                    // Check all 8 neighbors
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dy = -1; dy <= 1; dy++) {
                            if (dx == 0 && dy == 0) {
                                continue;  // Skip self
                            }
                            int nx = x + dx;
                            int ny = y + dy;
                            if (isValidPosition(nx, ny)
                                    && copy[nx][ny].equals(Tileset.NOTHING)) {
                                tiles[nx][ny] = Tileset.WALL;
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Checks if the position is within world bounds.
     */
    private boolean isValidPosition(int x, int y) {
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT;
    }

    /**
     * Calculates the percentage of floor tiles in the world.
     * Useful for verifying the world meets the 50% coverage requirement.
     */
    public double getFloorCoverage() {
        int floorCount = 0;
        int totalTiles = WIDTH * HEIGHT;

        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                if (tiles[x][y].equals(Tileset.FLOOR)) {
                    floorCount++;
                }
            }
        }

        return (double) floorCount / totalTiles;
    }
}
