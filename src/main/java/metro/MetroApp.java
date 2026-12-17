package metro;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;

import javax.swing.*;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.nio.file.Path;
import java.util.*;
import java.util.List;

public class MetroApp extends JFrame {
    private static final int CHANGE_MIN = 5;
    private static final Color BG = new Color(0x0B1020);
    private static final Color PANEL = new Color(0x141A33);
    private static final Color ROW = new Color(0x1A2142);
    private static final Color BORDER = new Color(0x2A3260);
    private static final Color ACCENT = new Color(0x7C5CFF);
    private static final Color CYAN = new Color(0x22D3EE);
    private static final Color MUTED = new Color(0x8B93B8);

    private final MetroGraph graph;
    private final RouteFinder finder;
    private final JComboBox<String> fromBox, toBox;
    private final JList<String> closedList;
    private final JToggleButton[] modes = new JToggleButton[3];
    private final JLabel timeVal = value("--"), stopsVal = value("--"),
            changesVal = value("--"), fareVal = value("--");
    private final JPanel legsPanel = new JPanel();
    private final MapPanel map;

    public MetroApp(MetroGraph graph) {
        super("Smart Metro Route Finder");
        this.graph = graph;
        this.finder = new RouteFinder(graph);

        List<String> names = new ArrayList<>();
        for (Station s : graph.stations.values()) names.add(s.name);
        Collections.sort(names);
        String[] arr = names.toArray(new String[0]);
        fromBox = new JComboBox<>(arr);
        toBox = new JComboBox<>(arr);
        toBox.setSelectedIndex(arr.length - 1);
        closedList = new JList<>(arr);
        map = new MapPanel();

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(BG);
        ((JPanel) getContentPane()).setBorder(new EmptyBorder(14, 14, 14, 14));
        setLayout(new BorderLayout(14, 0));
        add(buildSidebar(), BorderLayout.WEST);
        add(buildMain(), BorderLayout.CENTER);

        showResult(null, false);
        setSize(1260, 800);
        setMinimumSize(new Dimension(1050, 700));
        setLocationRelativeTo(null);
    }

    // ================= Sidebar =================
    private JPanel buildSidebar() {
        RoundPanel p = new RoundPanel(PANEL, 24);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(16, 16, 16, 16));
        p.setPreferredSize(new Dimension(300, 0));

        addTo(p, new Banner());
        p.add(Box.createVerticalStrut(18));
        addTo(p, label("FROM"));
        addTo(p, fromBox);
        p.add(Box.createVerticalStrut(10));
        addTo(p, label("TO"));
        addTo(p, toBox);
        p.add(Box.createVerticalStrut(8));

        JButton swap = new JButton("\u21C5  Swap stations");
        swap.addActionListener(e -> {
            Object a = fromBox.getSelectedItem();
            fromBox.setSelectedItem(toBox.getSelectedItem());
            toBox.setSelectedItem(a);
        });
        addTo(p, swap);
        p.add(Box.createVerticalStrut(16));

        addTo(p, label("ROUTE TYPE"));
        String[] modeNames = {"Fastest", "Fewest stops", "Fewest interchanges"};
        ButtonGroup group = new ButtonGroup();
        for (int i = 0; i < 3; i++) {
            modes[i] = new JToggleButton(modeNames[i]);
            modes[i].putClientProperty("JButton.buttonType", "roundRect");
            group.add(modes[i]);
            addTo(p, modes[i]);
            p.add(Box.createVerticalStrut(5));
        }
        modes[0].setSelected(true);
        p.add(Box.createVerticalStrut(8));

        addTo(p, label("CLOSED STATIONS (CTRL + CLICK)"));
        JScrollPane sp = new JScrollPane(closedList);
        sp.setPreferredSize(new Dimension(100, 130));
        sp.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));
        sp.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(sp);
        p.add(Box.createVerticalStrut(16));

        JButton find = new JButton("Find route  \u2192");
        find.setFont(find.getFont().deriveFont(Font.BOLD, 15f));
        find.putClientProperty("JButton.buttonType", "roundRect");
        find.setPreferredSize(new Dimension(100, 44));
        find.addActionListener(e -> findRoute());
        addTo(p, find);
        getRootPane().setDefaultButton(find);
        p.add(Box.createVerticalGlue());
        return p;
    }

    private void addTo(JPanel p, JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        p.add(c);
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(MUTED);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 11f));
        l.setBorder(new EmptyBorder(0, 2, 4, 0));
        return l;
    }

    // ================= Main area =================
    private JPanel buildMain() {
        JPanel main = new JPanel(new BorderLayout(0, 14));
        main.setOpaque(false);

        JPanel stats = new JPanel(new GridLayout(1, 4, 12, 0));
        stats.setOpaque(false);
        stats.add(card(timeVal, "Total time", CYAN));
        stats.add(card(stopsVal, "Stops", ACCENT));
        stats.add(card(changesVal, "Interchanges", new Color(0xFF7A59)));
        stats.add(card(fareVal, "Fare", new Color(0x4ADE80)));
        main.add(stats, BorderLayout.NORTH);

        RoundPanel mapCard = new RoundPanel(PANEL, 24);
        mapCard.setLayout(new BorderLayout());
        mapCard.setBorder(new EmptyBorder(6, 6, 6, 6));
        mapCard.add(map, BorderLayout.CENTER);
        main.add(mapCard, BorderLayout.CENTER);

        legsPanel.setLayout(new BoxLayout(legsPanel, BoxLayout.Y_AXIS));
        legsPanel.setOpaque(false);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(legsPanel, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(wrap);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        RoundPanel legsCard = new RoundPanel(PANEL, 24);
        legsCard.setLayout(new BorderLayout());
        legsCard.setBorder(new EmptyBorder(10, 10, 10, 10));
        legsCard.setPreferredSize(new Dimension(0, 190));
        legsCard.add(scroll, BorderLayout.CENTER);
        main.add(legsCard, BorderLayout.SOUTH);
        return main;
    }

    private static JLabel value(String t) {
        JLabel l = new JLabel(t);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 26f));
        return l;
    }

    private JPanel card(JLabel val, String title, Color accent) {
        RoundPanel p = new RoundPanel(PANEL, 20);
        p.setLayout(new GridLayout(2, 1));
        p.setBorder(new EmptyBorder(10, 16, 10, 16));
        val.setForeground(accent);
        JLabel t = new JLabel(title);
        t.setForeground(MUTED);
        p.add(val);
        p.add(t);
        return p;
    }

    // ================= Searching =================
    private int selectedMode() {
        for (int i = 0; i < 3; i++) if (modes[i].isSelected()) return i;
        return 0;
    }

    private void findRoute() {
        int from = graph.nameToId.get(((String) fromBox.getSelectedItem()).toLowerCase());
        int to = graph.nameToId.get(((String) toBox.getSelectedItem()).toLowerCase());

        finder.clearClosed();
        Set<Integer> closed = new HashSet<>();
        for (String n : closedList.getSelectedValuesList()) {
            int id = graph.nameToId.get(n.toLowerCase());
            closed.add(id);
            finder.closeStation(id);
        }

        Route r;
        switch (selectedMode()) {
            case 0 -> r = finder.fastest(from, to, CHANGE_MIN);
            case 1 -> r = finder.routeFromPath(finder.fewestStops(from, to));
            default -> r = finder.fastest(from, to, 100);
        }
        showResult(r, true);
        map.setRoute(r, closed);
    }

    // ================= Results =================
    private void showResult(Route r, boolean searched) {
        legsPanel.removeAll();
        if (!searched) {
            reset();
            legsPanel.add(message("Pick two stations and press Find route."));
        } else if (r == null) {
            reset();
            legsPanel.add(message("No route found. A closed station may be blocking every path."));
        } else if (r.lineUsed.isEmpty()) {
            reset();
            legsPanel.add(message("You are already at your destination."));
        } else {
            timeVal.setText((r.travelMinutes + r.interchanges * CHANGE_MIN) + " min");
            stopsVal.setText(String.valueOf(r.stops()));
            changesVal.setText(String.valueOf(r.interchanges));
            fareVal.setText("Rs " + FareCalculator.fare(r.stops()));

            int i = 0;
            while (i < r.lineUsed.size()) {
                String line = r.lineUsed.get(i);
                int j = i;
                while (j < r.lineUsed.size() && r.lineUsed.get(j).equals(line)) j++;
                List<String> segNames = new ArrayList<>();
                for (int k = i; k <= j; k++) segNames.add(graph.stations.get(r.stations.get(k)).name);
                legsPanel.add(leg(line, segNames, j - i));
                legsPanel.add(Box.createVerticalStrut(8));
                if (j < r.lineUsed.size()) {
                    String at = graph.stations.get(r.stations.get(j)).name;
                    JLabel c = new JLabel("\u21AA  Change at " + at + "  (+" + CHANGE_MIN + " min)");
                    c.setForeground(MUTED);
                    c.setBorder(new EmptyBorder(0, 10, 8, 0));
                    c.setAlignmentX(Component.LEFT_ALIGNMENT);
                    legsPanel.add(c);
                }
                i = j;
            }
        }
        legsPanel.revalidate();
        legsPanel.repaint();
    }

    private void reset() {
        timeVal.setText("--");
        stopsVal.setText("--");
        changesVal.setText("--");
        fareVal.setText("--");
    }

    private JLabel message(String t) {
        JLabel l = new JLabel(t);
        l.setForeground(MUTED);
        l.setBorder(new EmptyBorder(6, 6, 6, 6));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private JPanel leg(String line, List<String> names, int stops) {
        RoundPanel row = new RoundPanel(ROW, 16);
        row.setLayout(new BorderLayout(14, 0));
        row.setBorder(new EmptyBorder(10, 12, 10, 12));
        JPanel bw = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        bw.setOpaque(false);
        bw.add(new Badge(line + " Line", lineColor(line)));
        JLabel text = new JLabel("<html><body style='width:480px'>"
                + String.join(" &rarr; ", names)
                + "<br><span style='color:#8B93B8'>" + stops
                + (stops == 1 ? " stop" : " stops") + "</span></body></html>");
        row.add(bw, BorderLayout.WEST);
        row.add(text, BorderLayout.CENTER);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    static Color lineColor(String line) {
        switch (line.toLowerCase()) {
            case "red":    return new Color(0xFF4D6D);
            case "blue":   return new Color(0x3B9EFF);
            case "green":  return new Color(0x3DDC84);
            case "yellow": return new Color(0xFFC933);
            default: return Color.getHSBColor((Math.abs(line.hashCode()) % 360) / 360f, 0.6f, 0.9f);
        }
    }

    // ================= Custom components =================
    static class RoundPanel extends JPanel {
        private final Color fill;
        private final int arc;
        RoundPanel(Color fill, int arc) {
            this.fill = fill;
            this.arc = arc;
            setOpaque(false);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.setColor(BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    static class Badge extends JLabel {
        private final Color c;
        Badge(String text, Color c) {
            super(text, CENTER);
            this.c = c;
            setOpaque(false);
            double lum = 0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue();
            setForeground(lum > 150 ? Color.BLACK : Color.WHITE);
            setFont(getFont().deriveFont(Font.BOLD));
            setBorder(new EmptyBorder(5, 14, 5, 14));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(c);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    static class Banner extends JComponent {
        Banner() { setPreferredSize(new Dimension(100, 90)); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, ACCENT, getWidth(), getHeight(), CYAN));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 22, 22);
            g2.setColor(Color.WHITE);
            g2.setFont(getFont().deriveFont(Font.BOLD, 24f));
            g2.drawString("Smart Metro", 18, 40);
            g2.setFont(getFont().deriveFont(Font.PLAIN, 13f));
            g2.setColor(new Color(255, 255, 255, 210));
            g2.drawString("Find the best way across the city", 18, 64);
            g2.dispose();
        }
    }

    // ================= Animated network map =================
    class MapPanel extends JPanel {
        private final Map<Integer, double[]> pos = new HashMap<>();
        private Route route;
        private Set<Integer> closed = new HashSet<>();
        private double drawn = 0;
        private final Timer timer;

        MapPanel() {
            setOpaque(false);
            computeLayout();
            timer = new Timer(16, e -> {
                drawn += 0.12;
                int n = route == null ? 0 : route.lineUsed.size();
                if (drawn >= n) { drawn = n; ((Timer) e.getSource()).stop(); }
                repaint();
            });
        }

        void setRoute(Route r, Set<Integer> closedSet) {
            this.route = r;
            this.closed = closedSet;
            this.drawn = 0;
            if (r != null) timer.restart(); else timer.stop();
            repaint();
        }

        // Spring layout: connected stations pull together, all stations push apart
        private void computeLayout() {
            List<Integer> ids = new ArrayList<>(graph.stations.keySet());
            Collections.sort(ids);
            int n = ids.size();
            Map<Integer, Integer> idx = new HashMap<>();
            for (int i = 0; i < n; i++) idx.put(ids.get(i), i);
            Random rnd = new Random(7);
            double[][] p = new double[n][2];
            for (double[] a : p) { a[0] = rnd.nextDouble(); a[1] = rnd.nextDouble(); }
            double k = Math.sqrt(1.0 / n);

            for (int it = 0; it < 600; it++) {
                double t = 0.1 * (1 - it / 600.0) + 0.002;
                double[][] d = new double[n][2];
                for (int i = 0; i < n; i++)
                    for (int j = i + 1; j < n; j++) {
                        double dx = p[i][0] - p[j][0], dy = p[i][1] - p[j][1];
                        double dist = Math.max(0.001, Math.hypot(dx, dy));
                        double f = k * k / dist;
                        d[i][0] += dx / dist * f; d[i][1] += dy / dist * f;
                        d[j][0] -= dx / dist * f; d[j][1] -= dy / dist * f;
                    }
                for (Map.Entry<Integer, List<Edge>> en : graph.adj.entrySet())
                    for (Edge e : en.getValue()) {
                        if (en.getKey() > e.to) continue;
                        int a = idx.get(en.getKey()), b = idx.get(e.to);
                        double dx = p[a][0] - p[b][0], dy = p[a][1] - p[b][1];
                        double dist = Math.max(0.001, Math.hypot(dx, dy));
                        double f = dist * dist / k;
                        d[a][0] -= dx / dist * f; d[a][1] -= dy / dist * f;
                        d[b][0] += dx / dist * f; d[b][1] += dy / dist * f;
                    }
                for (int i = 0; i < n; i++) {
                    double len = Math.hypot(d[i][0], d[i][1]);
                    if (len > 0) {
                        double m = Math.min(len, t);
                        p[i][0] += d[i][0] / len * m;
                        p[i][1] += d[i][1] / len * m;
                    }
                }
            }
            double minX = 1e9, maxX = -1e9, minY = 1e9, maxY = -1e9;
            for (double[] a : p) {
                minX = Math.min(minX, a[0]); maxX = Math.max(maxX, a[0]);
                minY = Math.min(minY, a[1]); maxY = Math.max(maxY, a[1]);
            }
            for (int i = 0; i < n; i++)
                pos.put(ids.get(i), new double[]{
                        (p[i][0] - minX) / (maxX - minX), (p[i][1] - minY) / (maxY - minY)});
        }

        private Point2D.Double at(int id) {
            double[] a = pos.get(id);
            int mx = 60, my = 40;
            return new Point2D.Double(mx + a[0] * (getWidth() - 2 * mx), my + a[1] * (getHeight() - 2 * my));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean hasRoute = route != null && !route.lineUsed.isEmpty();

            // all tracks (dimmed when a route is shown)
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (Map.Entry<Integer, List<Edge>> en : graph.adj.entrySet())
                for (Edge e : en.getValue()) {
                    if (en.getKey() > e.to) continue;
                    Color c = lineColor(e.line);
                    g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), hasRoute ? 70 : 150));
                    g2.draw(new Line2D.Double(at(en.getKey()), at(e.to)));
                }

            // glowing animated route
            Set<Integer> onRoute = new HashSet<>();
            Point2D.Double head = null;
            if (hasRoute) {
                onRoute.addAll(route.stations);
                for (int i = 0; i < route.lineUsed.size(); i++) {
                    double frac = Math.min(1, Math.max(0, drawn - i));
                    if (frac <= 0) break;
                    Point2D.Double a = at(route.stations.get(i)), b = at(route.stations.get(i + 1));
                    Point2D.Double end = new Point2D.Double(a.x + (b.x - a.x) * frac, a.y + (b.y - a.y) * frac);
                    Color c = lineColor(route.lineUsed.get(i));
                    g2.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 55));
                    g2.draw(new Line2D.Double(a, end));
                    g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.setColor(c);
                    g2.draw(new Line2D.Double(a, end));
                    head = end;
                }
            }

            // stations and labels
            g2.setFont(getFont().deriveFont(11f));
            for (Station s : graph.stations.values()) {
                Point2D.Double p = at(s.id);
                boolean r = onRoute.contains(s.id);
                double rad = r || s.isInterchange() ? 7 : 4.5;
                g2.setColor(BG);
                g2.fill(new java.awt.geom.Ellipse2D.Double(p.x - rad, p.y - rad, rad * 2, rad * 2));
                g2.setStroke(new BasicStroke(2.2f));
                g2.setColor(closed.contains(s.id) ? new Color(0xFF3B3B) : r ? Color.WHITE : s.isInterchange() ? new Color(0xC9CEF0) : MUTED);
                g2.draw(new java.awt.geom.Ellipse2D.Double(p.x - rad, p.y - rad, rad * 2, rad * 2));
                if (closed.contains(s.id)) {
                    g2.draw(new Line2D.Double(p.x - 4, p.y - 4, p.x + 4, p.y + 4));
                    g2.draw(new Line2D.Double(p.x - 4, p.y + 4, p.x + 4, p.y - 4));
                }
                g2.setFont(getFont().deriveFont(r ? Font.BOLD : Font.PLAIN, 11f));
                g2.setColor(r ? Color.WHITE : MUTED);
                g2.drawString(s.name, (float) (p.x + 10), (float) (p.y - 9));
            }

            // glowing head of the animation
            if (head != null && timer.isRunning()) {
                g2.setColor(new Color(255, 255, 255, 90));
                g2.fill(new java.awt.geom.Ellipse2D.Double(head.x - 11, head.y - 11, 22, 22));
                g2.setColor(Color.WHITE);
                g2.fill(new java.awt.geom.Ellipse2D.Double(head.x - 5, head.y - 5, 10, 10));
            }
            g2.dispose();
        }
    }

    // ================= Start =================
    public static void main(String[] args) throws Exception {
        MetroGraph g = new MetroGraph();
        g.load(Path.of("data/stations.csv"), Path.of("data/connections.csv"));

        FlatLaf.setGlobalExtraDefaults(Map.of("@accentColor", "#7C5CFF", "@background", "#0B1020"));
        FlatDarkLaf.setup();
        UIManager.put("Component.arc", 16);
        UIManager.put("Button.arc", 16);
        UIManager.put("TextComponent.arc", 16);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.width", 10);

        SwingUtilities.invokeLater(() -> new MetroApp(g).setVisible(true));
    }
}
