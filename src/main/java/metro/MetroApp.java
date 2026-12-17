package metro;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MetroApp extends JFrame {
    private static final int CHANGE_MIN = 5;
    private static final String ARROW = " \u2192 ";

    private final MetroGraph graph;
    private final RouteFinder finder;
    private final JComboBox<String> fromBox;
    private final JComboBox<String> toBox;
    private final JComboBox<String> modeBox;
    private final JList<String> closedList;
    private final JPanel resultPanel = new JPanel();

    private boolean dark = true;
    private Route lastRoute = null;
    private boolean searched = false;

    public MetroApp(MetroGraph graph) {
        super("Smart Metro Route Finder");
        this.graph = graph;
        this.finder = new RouteFinder(graph);

        List<String> names = new ArrayList<>();
        for (Station s : graph.stations.values()) names.add(s.name);
        Collections.sort(names);
        String[] nameArray = names.toArray(new String[0]);

        fromBox = new JComboBox<>(nameArray);
        toBox = new JComboBox<>(nameArray);
        toBox.setSelectedIndex(nameArray.length - 1);
        modeBox = new JComboBox<>(new String[]{"Fastest", "Fewest stops", "Fewest interchanges"});
        closedList = new JList<>(nameArray);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        add(buildControls(), BorderLayout.WEST);

        resultPanel.setLayout(new BoxLayout(resultPanel, BoxLayout.Y_AXIS));
        resultPanel.setBorder(new EmptyBorder(16, 16, 16, 16));
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.add(resultPanel, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(wrapper);
        scroll.setBorder(null);
        add(scroll, BorderLayout.CENTER);

        showResult();
        setSize(900, 640);
        setMinimumSize(new Dimension(760, 520));
        setLocationRelativeTo(null);
    }

    // ---------------- Left panel with controls ----------------
    private JPanel buildControls() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(16, 16, 16, 16));
        p.setPreferredSize(new Dimension(290, 0));

        JLabel title = new JLabel("Metro Route Finder");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        addTo(p, title);
        p.add(Box.createVerticalStrut(16));

        addTo(p, new JLabel("From"));
        addTo(p, fromBox);
        p.add(Box.createVerticalStrut(10));
        addTo(p, new JLabel("To"));
        addTo(p, toBox);
        p.add(Box.createVerticalStrut(10));

        JButton swap = new JButton("Swap stations");
        swap.addActionListener(e -> {
            Object a = fromBox.getSelectedItem();
            fromBox.setSelectedItem(toBox.getSelectedItem());
            toBox.setSelectedItem(a);
        });
        addTo(p, swap);
        p.add(Box.createVerticalStrut(10));

        addTo(p, new JLabel("Route type"));
        addTo(p, modeBox);
        p.add(Box.createVerticalStrut(10));

        addTo(p, new JLabel("Closed stations (Ctrl+click)"));
        JScrollPane listScroll = new JScrollPane(closedList);
        listScroll.setPreferredSize(new Dimension(100, 150));
        listScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
        addTo(p, listScroll);
        p.add(Box.createVerticalStrut(14));

        JButton find = new JButton("Find route");
        find.putClientProperty("JButton.buttonType", "roundRect");
        find.addActionListener(e -> findRoute());
        addTo(p, find);
        getRootPane().setDefaultButton(find);
        p.add(Box.createVerticalStrut(8));

        JButton theme = new JButton("Switch light / dark");
        theme.addActionListener(e -> toggleTheme());
        addTo(p, theme);

        p.add(Box.createVerticalGlue());
        return p;
    }

    private void addTo(JPanel p, JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        Dimension pref = c.getPreferredSize();
        if (c.getMaximumSize().width != Integer.MAX_VALUE || !(c instanceof JScrollPane)) {
            c.setMaximumSize(new Dimension(Integer.MAX_VALUE, pref.height));
        }
        p.add(c);
    }

    // ---------------- Searching ----------------
    private void findRoute() {
        String f = (String) fromBox.getSelectedItem();
        String t = (String) toBox.getSelectedItem();
        int from = graph.nameToId.get(f.toLowerCase());
        int to = graph.nameToId.get(t.toLowerCase());

        finder.clearClosed();
        for (String n : closedList.getSelectedValuesList()) {
            finder.closeStation(graph.nameToId.get(n.toLowerCase()));
        }

        Route r;
        switch (modeBox.getSelectedIndex()) {
            case 0:
                r = finder.fastest(from, to, CHANGE_MIN);
                break;
            case 1:
                r = finder.routeFromPath(finder.fewestStops(from, to));
                break;
            default:
                r = finder.fastest(from, to, 100);
                break;
        }
        lastRoute = r;
        searched = true;
        showResult();
    }

    private void toggleTheme() {
        dark = !dark;
        FlatLaf.setup(dark ? new FlatDarkLaf() : new FlatLightLaf());
        FlatLaf.updateUI();
        showResult();
    }

    // ---------------- Showing the result ----------------
    private void showResult() {
        resultPanel.removeAll();

        if (!searched) {
            resultPanel.add(message("Choose your stations and press Find route."));
        } else if (lastRoute == null) {
            resultPanel.add(message("No route found. A closed station may be blocking every path."));
        } else if (lastRoute.lineUsed.isEmpty()) {
            resultPanel.add(message("You are already at your destination."));
        } else {
            Route r = lastRoute;
            int total = r.travelMinutes + r.interchanges * CHANGE_MIN;

            JPanel cards = new JPanel(new GridLayout(1, 4, 10, 0));
            cards.add(card(total + " min", "Total time"));
            cards.add(card(String.valueOf(r.stops()), "Stops"));
            cards.add(card(String.valueOf(r.interchanges), "Interchanges"));
            cards.add(card("Rs " + FareCalculator.fare(r.stops()), "Fare"));
            cards.setAlignmentX(Component.LEFT_ALIGNMENT);
            cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, cards.getPreferredSize().height));
            resultPanel.add(cards);
            resultPanel.add(Box.createVerticalStrut(14));

            int i = 0;
            while (i < r.lineUsed.size()) {
                String line = r.lineUsed.get(i);
                int j = i;
                while (j < r.lineUsed.size() && r.lineUsed.get(j).equals(line)) j++;

                List<String> segNames = new ArrayList<>();
                for (int k = i; k <= j; k++) {
                    segNames.add(graph.stations.get(r.stations.get(k)).name);
                }
                resultPanel.add(leg(line, segNames, j - i));

                if (j < r.lineUsed.size()) {
                    String at = graph.stations.get(r.stations.get(j)).name;
                    JLabel change = new JLabel("Change at " + at + "  (+" + CHANGE_MIN + " min)");
                    change.setForeground(UIManager.getColor("Label.disabledForeground"));
                    change.setBorder(new EmptyBorder(8, 12, 8, 0));
                    change.setAlignmentX(Component.LEFT_ALIGNMENT);
                    resultPanel.add(change);
                }
                i = j;
            }
        }

        resultPanel.revalidate();
        resultPanel.repaint();
    }

    private JLabel message(String text) {
        JLabel l = new JLabel(text);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setForeground(UIManager.getColor("Label.disabledForeground"));
        return l;
    }

    private JPanel card(String value, String title) {
        JPanel p = new JPanel(new GridLayout(2, 1));
        p.setBorder(cardBorder());
        JLabel v = new JLabel(value);
        v.setFont(v.getFont().deriveFont(Font.BOLD, 20f));
        JLabel t = new JLabel(title);
        t.setForeground(UIManager.getColor("Label.disabledForeground"));
        p.add(v);
        p.add(t);
        return p;
    }

    private JPanel leg(String line, List<String> names, int stops) {
        JPanel p = new JPanel(new BorderLayout(14, 0));
        p.setBorder(cardBorder());

        Color bg = lineColor(line);
        double lum = 0.299 * bg.getRed() + 0.587 * bg.getGreen() + 0.114 * bg.getBlue();
        JLabel badge = new JLabel(line + " Line", SwingConstants.CENTER);
        badge.setOpaque(true);
        badge.setBackground(bg);
        badge.setForeground(lum > 150 ? Color.BLACK : Color.WHITE);
        badge.setFont(badge.getFont().deriveFont(Font.BOLD));
        badge.setBorder(new EmptyBorder(4, 12, 4, 12));
        JPanel badgeWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        badgeWrap.setOpaque(false);
        badgeWrap.add(badge);

        JLabel text = new JLabel("<html><body style='width:380px'>"
                + String.join(ARROW, names)
                + "<br><span style='color:gray'>" + stops + (stops == 1 ? " stop" : " stops")
                + "</span></body></html>");

        p.add(badgeWrap, BorderLayout.WEST);
        p.add(text, BorderLayout.CENTER);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
        return p;
    }

    private javax.swing.border.Border cardBorder() {
        Color c = UIManager.getColor("Component.borderColor");
        if (c == null) c = Color.GRAY;
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(c),
                new EmptyBorder(10, 12, 10, 12));
    }

    private static Color lineColor(String line) {
        switch (line.toLowerCase()) {
            case "red":    return new Color(0xE53935);
            case "blue":   return new Color(0x1E88E5);
            case "green":  return new Color(0x43A047);
            case "yellow": return new Color(0xF9A825);
            default:
                return Color.getHSBColor((Math.abs(line.hashCode()) % 360) / 360f, 0.6f, 0.8f);
        }
    }

    // ---------------- Start the app ----------------
    public static void main(String[] args) throws Exception {
        MetroGraph g = new MetroGraph();
        g.load(Path.of("data/stations.csv"), Path.of("data/connections.csv"));
        FlatDarkLaf.setup();
        SwingUtilities.invokeLater(() -> new MetroApp(g).setVisible(true));
    }
}