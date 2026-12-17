package metro;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class MetroGraph {
    public final Map<Integer, Station> stations = new HashMap<>();
    public final Map<String, Integer> nameToId = new HashMap<>();
    public final Map<Integer, List<Edge>> adj = new HashMap<>();

    public void load(Path stationsFile, Path connectionsFile) throws IOException {
        List<String> sLines = Files.readAllLines(stationsFile);
        for (int i = 1; i < sLines.size(); i++) {          // skip header
            String row = sLines.get(i).trim();
            if (row.isEmpty()) continue;
            String[] p = row.split(",");
            int id = Integer.parseInt(p[0].trim());
            String name = p[1].trim();
            stations.put(id, new Station(id, name));
            nameToId.put(name.toLowerCase(), id);
            adj.put(id, new ArrayList<>());
        }

        List<String> cLines = Files.readAllLines(connectionsFile);
        for (int i = 1; i < cLines.size(); i++) {
            String row = cLines.get(i).trim();
            if (row.isEmpty()) continue;
            String[] p = row.split(",");
            int from = Integer.parseInt(p[0].trim());
            int to = Integer.parseInt(p[1].trim());
            String line = p[2].trim();
            int minutes = Integer.parseInt(p[3].trim());
            addConnection(from, to, line, minutes);
        }
    }

    private void addConnection(int from, int to, String line, int minutes) {
        adj.get(from).add(new Edge(to, line, minutes));
        adj.get(to).add(new Edge(from, line, minutes));    // two-way
        stations.get(from).lines.add(line);
        stations.get(to).lines.add(line);
    }

    public void print() {
        for (Station s : stations.values()) {
            System.out.println(s.name + " " + s.lines
                    + (s.isInterchange() ? "  [INTERCHANGE]" : ""));
            for (Edge e : adj.get(s.id)) {
                System.out.println("   -> " + stations.get(e.to).name
                        + " (" + e.line + ", " + e.minutes + " min)");
            }
        }
    }
}