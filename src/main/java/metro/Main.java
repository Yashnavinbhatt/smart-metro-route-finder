package metro;

import java.nio.file.Path;

public class Main {
    static final int CHANGE_MIN = 5;

    public static void main(String[] args) throws Exception {
        MetroGraph graph = new MetroGraph();
        graph.load(Path.of("data/stations.csv"), Path.of("data/connections.csv"));

        RouteFinder finder = new RouteFinder(graph);
        int from = graph.nameToId.get("central");
        int to = graph.nameToId.get("harbor");

        System.out.println("=== Fewest stops (BFS): Central to Harbor ===");
        show(graph, finder.routeFromPath(finder.fewestStops(from, to)));

        System.out.println("\n=== Fastest ===");
        show(graph, finder.fastest(from, to, CHANGE_MIN));

        System.out.println("\n=== Fewest interchanges ===");
        show(graph, finder.fastest(from, to, 100));

        System.out.println("\n=== Central to Stadium with Lake View closed ===");
        finder.closeStation(graph.nameToId.get("lake view"));
        show(graph, finder.fastest(from, graph.nameToId.get("stadium"), CHANGE_MIN));
        finder.clearClosed();
    }

    static void show(MetroGraph g, Route r) {
        if (r == null) {
            System.out.println("No route found");
            return;
        }
        String current = null;
        StringBuilder seg = new StringBuilder();
        for (int i = 0; i < r.lineUsed.size(); i++) {
            String line = r.lineUsed.get(i);
            if (!line.equals(current)) {
                if (current != null) System.out.println(current + " Line: " + seg);
                current = line;
                seg = new StringBuilder(g.stations.get(r.stations.get(i)).name);
            }
            seg.append(" -> ").append(g.stations.get(r.stations.get(i + 1)).name);
        }
        if (current != null) System.out.println(current + " Line: " + seg);
        int total = r.travelMinutes + r.interchanges * CHANGE_MIN;
        System.out.println("Stops: " + r.stops() + ", Interchanges: " + r.interchanges
                + ", Time: " + total + " min, Fare: Rs " + FareCalculator.fare(r.stops()));
    }
}