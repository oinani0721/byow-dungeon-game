package core;

import utils.FileUtils;

/**
 * Handles saving and loading game state.
 * Save format:
 *   SEED:<seed>
 *   INPUTS:<input history>
 *   EXPLORED:<explored tiles bitmap>
 */
public class GameState {
    private static final String SAVE_FILE = "save.txt";

    private long seed;
    private String inputHistory;
    private String exploredData;

    /**
     * Creates a new game state with the given parameters.
     */
    public GameState(long seed, String inputHistory, String exploredData) {
        this.seed = seed;
        this.inputHistory = inputHistory;
        this.exploredData = exploredData;
    }

    /**
     * Saves the current game state to file.
     *
     * @param seed The world seed
     * @param inputHistory All input keys since game start
     * @param exploredData The explored tiles bitmap (for fog of war)
     */
    public static void save(long seed, String inputHistory, String exploredData) {
        StringBuilder sb = new StringBuilder();
        sb.append("SEED:").append(seed).append("\n");
        sb.append("INPUTS:").append(inputHistory != null ? inputHistory : "").append("\n");
        sb.append("EXPLORED:").append(exploredData != null ? exploredData : "");

        FileUtils.writeFile(SAVE_FILE, sb.toString());
    }

    /**
     * Loads game state from the save file.
     * @return GameState object if file exists and is valid, null otherwise
     */
    public static GameState load() {
        if (!FileUtils.fileExists(SAVE_FILE)) {
            return null;
        }

        String content = FileUtils.readFile(SAVE_FILE);
        if (content == null || content.isEmpty()) {
            return null;
        }

        return parse(content);
    }

    /**
     * Parses the save file content into a GameState object.
     */
    private static GameState parse(String content) {
        String[] lines = content.split("\n");

        long seed = 0;
        String inputHistory = "";
        String exploredData = "";

        for (String line : lines) {
            if (line.startsWith("SEED:")) {
                try {
                    seed = Long.parseLong(line.substring(5));
                } catch (NumberFormatException e) {
                    return null;  // Invalid save file
                }
            } else if (line.startsWith("INPUTS:")) {
                inputHistory = line.substring(7);
            } else if (line.startsWith("EXPLORED:")) {
                exploredData = line.substring(9);
            }
        }

        return new GameState(seed, inputHistory, exploredData);
    }

    /**
     * Checks if a save file exists.
     */
    public static boolean saveExists() {
        return FileUtils.fileExists(SAVE_FILE);
    }

    /**
     * Deletes the save file.
     */
    public static void deleteSave() {
        if (saveExists()) {
            try {
                java.nio.file.Files.delete(java.nio.file.Paths.get(SAVE_FILE));
            } catch (Exception e) {
                // Ignore deletion errors
            }
        }
    }

    // Getters
    public long getSeed() {
        return seed;
    }

    public String getInputHistory() {
        return inputHistory;
    }

    public String getExploredData() {
        return exploredData;
    }
}
