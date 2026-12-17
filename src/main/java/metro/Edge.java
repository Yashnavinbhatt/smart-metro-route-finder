package metro;

public class Edge {
    public final int to;
    public final String line;
    public final int minutes;

    public Edge(int to, String line, int minutes) {
        this.to = to;
        this.line = line;
        this.minutes = minutes;
    }
}