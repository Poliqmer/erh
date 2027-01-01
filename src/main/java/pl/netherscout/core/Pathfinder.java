package pl.netherscout.core;

import java.util.*;

/** A* po blokach dla bota chodzącego pieszo. */
public final class Pathfinder {
    public record Node(int x, int y, int z, double feet) {}

    private static final class Entry {
        final Node node;
        final Entry parent;
        final double g, f;

        Entry(Node node, Entry parent, double g, double f) {
            this.node = node;
            this.parent = parent;
            this.g = g;
            this.f = f;
        }
    }

    private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static final double MAX_JUMP = 1.2;

    private Pathfinder() {}

    private static boolean clear(BlockGrid g, int x, int y, int z) {
        return g.height(x, y, z) == 0 && !g.danger(x, y, z);
    }

    /** Węzeł, w którym bot może stać w bloku (x,y,z), albo null. */
    public static Node standable(BlockGrid g, int x, int y, int z) {
        double cur = g.height(x, y, z);
        double below = g.height(x, y - 1, z);
        if (cur < 0 || below < 0 || g.danger(x, y, z)) return null;
        double feet;
        if (cur > 0 && cur <= 0.5) {
            feet = y + cur;
            if (!clear(g, x, y + 2, z)) return null;
        } else if (cur == 0 && below > 0.5 && !g.danger(x, y - 1, z)) {
            feet = y - 1 + below;
            if (below > 1 && !clear(g, x, y + 2, z)) return null;
        } else {
            return null;
        }
        return clear(g, x, y + 1, z) ? new Node(x, y, z, feet) : null;
    }

    private static Node neighbour(BlockGrid g, Node from, int x, int z) {
        for (int dy = 1; dy >= -3; dy--) {
            Node n = standable(g, x, from.y + dy, z);
            if (n == null) continue;
            double rise = n.feet - from.feet;
            if (rise > MAX_JUMP) continue;
            if (rise > 0.6 && !clear(g, from.x, from.y + 2, from.z)) continue;
            boolean open = true;
            // przy zejściu kolumna nad celem musi być pusta
            for (int yy = n.y + 2; yy <= from.y + 1; yy++) {
                if (!clear(g, x, yy, z)) {
                    open = false;
                    break;
                }
            }
            if (open) return n;
        }
        return null;
    }

    /**
     * Ścieżka od start do kolumny (tx,tz). Gdy celu nie da się osiągnąć, zwraca drogę
     * do najbliższego mu węzła. Pusta lista = brak jakiegokolwiek postępu.
     *
     * @param preferredY preferowana wysokość, 0 = bez preferencji
     */
    public static List<Node> find(BlockGrid g, Node start, int tx, int tz, int preferredY, int maxExpanded) {
        PriorityQueue<Entry> open = new PriorityQueue<>(Comparator.comparingDouble(e -> e.f));
        Map<Node, Double> best = new HashMap<>();
        double startH = Math.hypot(start.x - tx, start.z - tz);
        Entry closest = new Entry(start, null, 0, startH);
        double closestH = startH;
        open.add(closest);
        best.put(start, 0.0);

        int expanded = 0;
        while (!open.isEmpty() && expanded++ < maxExpanded) {
            Entry cur = open.poll();
            if (cur.g > best.get(cur.node)) continue;
            double h = Math.hypot(cur.node.x - tx, cur.node.z - tz);
            if (h < closestH) {
                closestH = h;
                closest = cur;
            }
            if (h <= 1.5) break;

            for (int[] d : DIRS) {
                boolean diagonal = d[0] != 0 && d[1] != 0;
                Node n = neighbour(g, cur.node, cur.node.x + d[0], cur.node.z + d[1]);
                if (n == null) continue;
                if (diagonal) {
                    // po skosie tylko po płaskim i bez ścinania rogów
                    if (n.y != cur.node.y
                            || standable(g, cur.node.x + d[0], cur.node.y, cur.node.z) == null
                            || standable(g, cur.node.x, cur.node.y, cur.node.z + d[1]) == null) continue;
                }
                double cost = cur.g + (diagonal ? 1.414 : 1.0) + Math.abs(n.feet - cur.node.feet) * 0.5;
                if (preferredY > 0) cost += Math.abs(n.y - preferredY) * 0.05;
                Double old = best.get(n);
                if (old != null && old <= cost) continue;
                best.put(n, cost);
                open.add(new Entry(n, cur, cost, cost + Math.hypot(n.x - tx, n.z - tz)));
            }
        }

        LinkedList<Node> path = new LinkedList<>();
        for (Entry e = closest; e.parent != null; e = e.parent) path.addFirst(e.node);
        return new ArrayList<>(path);
    }
}
