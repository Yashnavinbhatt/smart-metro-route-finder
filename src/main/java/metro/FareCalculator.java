package metro;

public class FareCalculator {
    // Simple slab fare based on number of stops travelled
    public static int fare(int stops) {
        if (stops <= 0) return 0;
        if (stops <= 3) return 10;
        if (stops <= 6) return 20;
        return 30;
    }
}