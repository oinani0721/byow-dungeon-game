package core;

import edu.princeton.cs.algs4.StdDraw;
import tileengine.TETile;
import tileengine.Tileset;

import java.awt.Color;

/**
 * Renders a minimap in the corner of the screen.
 * Shows the entire world layout with the avatar position highlighted.
 */
public class Minimap {
    // Minimap configuration
    private static final double MINIMAP_SCALE = 0.15;  // Size relative to world
    private static final double PADDING = 1.0;          // Padding from edge
    private static final double BORDER_WIDTH = 0.3;     // Border thickness

    // Colors
    private static final Color FLOOR_COLOR = new Color(60, 100, 60);
    private static final Color WALL_COLOR = new Color(120, 80, 80);
    private static final Color AVATAR_COLOR = Color.YELLOW;
    private static final Color EXPLORED_COLOR = new Color(40, 60, 40);
    private static final Color UNEXPLORED_COLOR = new Color(20, 20, 20);
    private static final Color BORDER_COLOR = Color.WHITE;
    private static final Color BG_COLOR = new Color(0, 0, 0, 200);

    private int worldWidth;
    private int worldHeight;
    private int windowWidth;
    private int windowHeight;

    // Minimap position and size
    private double minimapWidth;
    private double minimapHeight;
    private double minimapX;  // Center X
    private double minimapY;  // Center Y

    /**
     * Creates a minimap renderer.
     *
     * @param worldWidth   Width of the game world in tiles
     * @param worldHeight  Height of the game world in tiles
     * @param windowWidth  Width of the window in tiles
     * @param windowHeight Height of the window in tiles
     */
    public Minimap(int worldWidth, int worldHeight, int windowWidth, int windowHeight) {
        this.worldWidth = worldWidth;
        this.worldHeight = worldHeight;
        this.windowWidth = windowWidth;
        this.windowHeight = windowHeight;

        // Calculate minimap dimensions
        this.minimapWidth = worldWidth * MINIMAP_SCALE;
        this.minimapHeight = worldHeight * MINIMAP_SCALE;

        // Position in top-right corner
        this.minimapX = windowWidth - PADDING - minimapWidth / 2;
        this.minimapY = windowHeight - PADDING - minimapHeight / 2 - 2;  // -2 for HUD space
    }

    /**
     * Renders the minimap showing the world layout.
     *
     * @param tiles      The world tiles
     * @param avatarX    Avatar X position
     * @param avatarY    Avatar Y position
     * @param fogOfWar   FogOfWar instance (can be null if fog disabled)
     * @param fogEnabled Whether fog of war is enabled
     */
    public void render(TETile[][] tiles, int avatarX, int avatarY,
                       FogOfWar fogOfWar, boolean fogEnabled) {
        // Draw background
        StdDraw.setPenColor(BG_COLOR);
        StdDraw.filledRectangle(minimapX, minimapY,
                minimapWidth / 2 + BORDER_WIDTH, minimapHeight / 2 + BORDER_WIDTH);

        // Draw border
        StdDraw.setPenColor(BORDER_COLOR);
        StdDraw.setPenRadius(0.002);
        StdDraw.rectangle(minimapX, minimapY,
                minimapWidth / 2 + BORDER_WIDTH / 2, minimapHeight / 2 + BORDER_WIDTH / 2);
        StdDraw.setPenRadius();  // Reset

        // Calculate tile size on minimap
        double tileWidth = minimapWidth / worldWidth;
        double tileHeight = minimapHeight / worldHeight;

        // Starting position (bottom-left of minimap)
        double startX = minimapX - minimapWidth / 2;
        double startY = minimapY - minimapHeight / 2;

        // Draw each tile
        for (int x = 0; x < worldWidth; x++) {
            for (int y = 0; y < worldHeight; y++) {
                double drawX = startX + x * tileWidth + tileWidth / 2;
                double drawY = startY + y * tileHeight + tileHeight / 2;

                Color tileColor = getTileColor(tiles[x][y], x, y, fogOfWar, fogEnabled);
                StdDraw.setPenColor(tileColor);
                StdDraw.filledRectangle(drawX, drawY, tileWidth / 2, tileHeight / 2);
            }
        }

        // Draw avatar position (larger and brighter)
        double avatarDrawX = startX + avatarX * tileWidth + tileWidth / 2;
        double avatarDrawY = startY + avatarY * tileHeight + tileHeight / 2;
        StdDraw.setPenColor(AVATAR_COLOR);
        StdDraw.filledCircle(avatarDrawX, avatarDrawY, tileWidth * 1.5);

        // Draw "MINIMAP" label
        StdDraw.setPenColor(Color.WHITE);
        StdDraw.setFont(new java.awt.Font("Monaco", java.awt.Font.PLAIN, 10));
        StdDraw.text(minimapX, minimapY + minimapHeight / 2 + BORDER_WIDTH + 0.3, "MINIMAP");
    }

    /**
     * Gets the color for a tile on the minimap.
     */
    private Color getTileColor(TETile tile, int x, int y,
                                FogOfWar fogOfWar, boolean fogEnabled) {
        // If fog of war is enabled, check visibility
        if (fogEnabled && fogOfWar != null) {
            if (!fogOfWar.isExplored(x, y)) {
                return UNEXPLORED_COLOR;
            }
        }

        // Determine color based on tile type
        if (tile.equals(Tileset.FLOOR)) {
            return FLOOR_COLOR;
        } else if (tile.equals(Tileset.WALL)) {
            return WALL_COLOR;
        } else if (tile.equals(Tileset.AVATAR)) {
            return AVATAR_COLOR;
        } else if (tile.equals(Tileset.NOTHING)) {
            return UNEXPLORED_COLOR;
        } else {
            // Other tiles (doors, etc.)
            return new Color(100, 100, 60);
        }
    }
}
