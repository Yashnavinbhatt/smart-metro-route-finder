package metro;

import java.util.List;

public class Route {
    public final List<Integer> stations;   // station ids, source to destination
    public final List<String> lineUsed;    // line for each leg (size = stations - 1)
    public final int travelMinutes;        // pure ride time, no interchange penalty
    public final int interchanges;

    public Route(List<Integer> stations, List<String> lineUsed, int travelMinutes, int interchanges) {
        this.stations = stations;
        this.lineUsed = lineUsed;
        this.travelMinutes = travelMinutes;
        this.interchanges = interchanges;
    }

    public int stops() {
        return stations.size() - 1;
    }
}