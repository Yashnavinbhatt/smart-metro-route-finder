package metro;

import java.util.*;

public class RouteFinder {
    private final MetroGraph graph;
    private final Set<Integer> closed = new HashSet<>();

    public RouteFinder(MetroGraph graph) {
        this.graph = graph;
    }

    // ---------- Closed station handling ----------
    public void closeStation(int id) { closed.add(id); }
    public void openStation(int id) { closed.remove(id); }
    public void clearClosed() { closed.clear(); }

    // ---------- BFS: fewest stops ----------
    public List<Integer> fewestStops(int source, int destination) {
        if (!graph.stations.containsKey(source) || !graph.stations.containsKey(destination)
                || closed.contains(source) || closed.contains(destination)) return new ArrayList<>();

        Queue<Integer> queue = new ArrayDeque<>();
        Map<Integer, Integer> parent = new HashMap<>();
        Set<Integer> visited = new HashSet<>();

        queue.add(source);
        visited.add(source);

        while (!queue.isEmpty()) {
            int current = queue.poll();
            if (current == destination) break;
            for (Edge e : graph.adj.get(current)) {
                if (closed.contains(e.to)) continue;
                if (!visited.contains(e.to)) {
                    visited.add(e.to);
                    parent.put(e.to, current);
                    queue.add(e.to);
                }
            }
        }

        if (!visited.contains(destination)) return new ArrayList<>();

        LinkedList<Integer> path = new LinkedList<>();
        for (Integer at = destination; at != null; at = parent.get(at)) {
            path.addFirst(at);
        }
        return path;
    }

    // Turns a list of station ids (from BFS) into a full Route with lines and times.
    // Returns null if the path is empty.
    public Route routeFromPath(List<Integer> path) {
        if (path.isEmpty()) return null;
        List<String> lines = new ArrayList<>();
        String prev = null;
        for (int i = 1; i < path.size(); i++) {
            String chosen = null;
            for (Edge e : graph.adj.get(path.get(i - 1))) {
                if (e.to == path.get(i)) {
                    if (chosen == null) chosen = e.line;
                    if (e.line.equals(prev)) chosen = e.line;   // prefer staying on the same line
                }
            }
            lines.add(chosen);
            prev = chosen;
        }
        return buildRoute(path, lines);
    }

    // ---------- Dijkstra: fastest route with interchange penalty ----------
    private static class Entry {
        final int station;
        final String line;
        final int cost;
        Entry(int station, String line, int cost) {
            this.station = station;
            this.line = line;
            this.cost = cost;
        }
    }

    private String key(int station, String line) {
        return station + "|" + line;
    }

    // Returns null if no route exists
    public Route fastest(int source, int destination, int interchangePenalty) {
        if (!graph.stations.containsKey(source) || !graph.stations.containsKey(destination)
                || closed.contains(source) || closed.contains(destination)) return null;

        PriorityQueue<Entry> pq = new PriorityQueue<>(Comparator.comparingInt((Entry e) -> e.cost));
        Map<String, Integer> dist = new HashMap<>();
        Map<String, String> parent = new HashMap<>();

        String startKey = key(source, "START");
        dist.put(startKey, 0);
        pq.add(new Entry(source, "START", 0));

        String endKey = null;
        while (!pq.isEmpty()) {
            Entry cur = pq.poll();
            String ck = key(cur.station, cur.line);
            if (cur.cost > dist.get(ck)) continue;          // outdated entry
            if (cur.station == destination) { endKey = ck; break; }

            for (Edge e : graph.adj.get(cur.station)) {
                if (closed.contains(e.to)) continue;
                boolean changing = !cur.line.equals("START") && !cur.line.equals(e.line);
                int newCost = cur.cost + e.minutes + (changing ? interchangePenalty : 0);
                String nk = key(e.to, e.line);
                if (newCost < dist.getOrDefault(nk, Integer.MAX_VALUE)) {
                    dist.put(nk, newCost);
                    parent.put(nk, ck);
                    pq.add(new Entry(e.to, e.line, newCost));
                }
            }
        }
        if (endKey == null) return null;

        // Rebuild path by walking back through parent
        LinkedList<String> keys = new LinkedList<>();
        for (String k = endKey; k != null; k = parent.get(k)) keys.addFirst(k);

        List<Integer> stations = new ArrayList<>();
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < keys.size(); i++) {
            String[] parts = keys.get(i).split("\\|");
            stations.add(Integer.parseInt(parts[0]));
            if (i >= 1) lines.add(parts[1]);
        }
        return buildRoute(stations, lines);
    }

    // Computes real ride time and number of line changes for a path
    private Route buildRoute(List<Integer> stations, List<String> lines) {
        int travel = 0;
        int interchanges = 0;
        for (int i = 0; i < lines.size(); i++) {
            for (Edge e : graph.adj.get(stations.get(i))) {
                if (e.to == stations.get(i + 1) && e.line.equals(lines.get(i))) {
                    travel += e.minutes;
                    break;
                }
            }
            if (i > 0 && !lines.get(i).equals(lines.get(i - 1))) interchanges++;
        }
        return new Route(stations, lines, travel, interchanges);
    }
}