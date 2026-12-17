package metro;

import java.util.HashSet;
import java.util.Set;

public class Station {
    public final int id;
    public final String name;
    public final Set<String> lines = new HashSet<>();

    public Station(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public boolean isInterchange() {
        return lines.size() > 1;
    }
}