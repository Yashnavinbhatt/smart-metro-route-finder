package metro;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RouteFinderTest {
    private MetroGraph graph;
    private RouteFinder finder;

    @BeforeEach
    void setUp() throws Exception {
        graph = new MetroGraph();
        graph.load(Path.of("data/stations.csv"), Path.of("data/connections.csv"));
        finder = new RouteFinder(graph);
    }

    private int id(String name) {
        return graph.nameToId.get(name.toLowerCase());
    }

    // ---------- Loading ----------

    @Test
    void loadsAllStations() {
        assertEquals(23, graph.stations.size());
    }

    @Test
    void detectsInterchangeStations() {
        assertTrue(graph.stations.get(id("Lake View")).isInterchange());
        assertTrue(graph.stations.get(id("Central")).isInterchange());
        assertFalse(graph.stations.get(id("Airport")).isInterchange());
    }

    // ---------- BFS ----------

    @Test
    void bfsFindsFewestStops() {
        List<Integer> path = finder.fewestStops(id("Central"), id("Harbor"));
        assertEquals(5, path.size());                 // 4 stops
        assertEquals(id("Central"), path.get(0));
        assertEquals(id("Harbor"), path.get(4));
    }

    @Test
    void bfsRouteHasLinesAndTime() {
        Route r = finder.routeFromPath(finder.fewestStops(id("Central"), id("Harbor")));
        assertEquals(4, r.stops());
        assertEquals(0, r.interchanges);
        assertEquals(25, r.travelMinutes);
    }

    // ---------- Dijkstra ----------

    @Test
    void fastestRouteUsesRedThenBlue() {
        Route r = finder.fastest(id("Central"), id("Harbor"), 5);
        assertEquals(19, r.travelMinutes);
        assertEquals(1, r.interchanges);
        assertEquals(5, r.stops());
    }

    @Test
    void highPenaltyGivesFewestInterchanges() {
        Route r = finder.fastest(id("Central"), id("Harbor"), 100);
        assertEquals(0, r.interchanges);
        for (String line : r.lineUsed) assertEquals("Yellow", line);
    }

    @Test
    void sameSourceAndDestinationGivesEmptyRoute() {
        Route r = finder.fastest(id("Central"), id("Central"), 5);
        assertNotNull(r);
        assertEquals(0, r.stops());
        assertTrue(r.lineUsed.isEmpty());
    }

    // ---------- Closed stations ----------

    @Test
    void closedStationForcesDetour() {
        finder.closeStation(id("Lake View"));
        Route r = finder.fastest(id("Central"), id("Stadium"), 5);
        assertNotNull(r);
        assertEquals(22, r.travelMinutes);
        assertEquals(2, r.interchanges);
        assertFalse(r.stations.contains(id("Lake View")));
    }

    @Test
    void closedDestinationGivesNoRoute() {
        finder.closeStation(id("Harbor"));
        assertNull(finder.fastest(id("Central"), id("Harbor"), 5));
        assertTrue(finder.fewestStops(id("Central"), id("Harbor")).isEmpty());
    }

    @Test
    void unreachableStationGivesNoRoute() {
        // Fort connects to the network only through Central
        finder.closeStation(id("Central"));
        assertNull(finder.fastest(id("Fort"), id("Airport"), 5));
    }

    @Test
    void reopeningStationRestoresRoute() {
        finder.closeStation(id("Harbor"));
        finder.clearClosed();
        assertNotNull(finder.fastest(id("Central"), id("Harbor"), 5));
    }

    // ---------- Fare ----------

    @Test
    void fareSlabs() {
        assertEquals(0, FareCalculator.fare(0));
        assertEquals(10, FareCalculator.fare(3));
        assertEquals(20, FareCalculator.fare(4));
        assertEquals(20, FareCalculator.fare(6));
        assertEquals(30, FareCalculator.fare(7));
    }
}