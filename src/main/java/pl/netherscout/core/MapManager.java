package pl.netherscout.core;

import java.util.ArrayList;
import java.util.List;

/** Znalezione punkty. Dane pochodzą wyłącznie z chunków odebranych przez boty. */
public final class MapManager {
    public record Point(String server, String dimension, String type, int x, int y, int z, int bot, String nick, long time) {}

    private static final int LIMIT = 5000;
    private final List<Point> points = new ArrayList<>();
    private boolean dirty;

    /** Dodaje punkt, o ile w promieniu 16 bloków nie ma już takiego samego typu. */
    public synchronized boolean add(Point p) {
        if (points.size() >= LIMIT) return false;
        for (Point o : points) {
            if (o.type().equals(p.type()) && o.server().equals(p.server()) && o.dimension().equals(p.dimension())
                    && Math.abs(o.x() - p.x()) <= 16 && Math.abs(o.z() - p.z()) <= 16 && Math.abs(o.y() - p.y()) <= 16) {
                return false;
            }
        }
        points.add(p);
        dirty = true;
        return true;
    }

    public synchronized List<Point> all() {
        return new ArrayList<>(points);
    }

    public synchronized void load(List<Point> loaded) {
        points.clear();
        if (loaded != null) points.addAll(loaded);
        dirty = false;
    }

    public synchronized void clear() {
        points.clear();
        dirty = true;
    }

    /** Zwraca true raz po zmianie. */
    public synchronized boolean takeDirty() {
        boolean d = dirty;
        dirty = false;
        return d;
    }
}
