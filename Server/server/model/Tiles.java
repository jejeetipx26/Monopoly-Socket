package server.model;
import java.util.ArrayList;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.io.IOException;
import java.util.List;

public class Tiles {
    private ArrayList<Tile> tiles;

    public Tiles() {
        this.tiles = new ArrayList<>();
        Path csv = Paths.get("server","data", "locations.csv").toAbsolutePath();
        if (Files.exists(csv)) {
            try {
                List<String> lines = Files.readAllLines(csv);
                for (int i = 1; i < lines.size(); i++) {
                    String line = lines.get(i).trim();
                    if (line.isEmpty()) continue;
                    String[] f = line.split(",", -1);
                    try {
                        int id = parseIntSafe(f, 0);
                        String type = getField(f, 1);
                        String name = getField(f, 2);
                        int price = parseIntSafe(f, 4);
                        int rent = parseIntSafe(f, 5);
                        Tile t = new Tile(id, name, price, rent, type);
                        tiles.add(t);
                    } catch (NumberFormatException ex) {
                        continue;
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private static String getField(String[] f, int idx) {
        if (idx < f.length) return f[idx].trim();
        return "";
    }

    private static int parseIntSafe(String[] f, int idx) {
        String s = getField(f, idx);
        if (s.equals("-") || s.isEmpty()) return 0;
        return Integer.parseInt(s);
    }

    public ArrayList<Tile> getTiles() { return tiles; }
}
