import pl.netherscout.core.*;
import java.util.*;

/** Testy logiki niezależnej od Minecrafta. Uruchomienie: sh test.sh */
public class CoreTest {
    static final class World implements BlockGrid {
        final Map<String, Double> blocks = new HashMap<>();
        final Set<String> lava = new HashSet<>();

        void set(int x, int y, int z, double h) {
            blocks.put(x + "," + y + "," + z, h);
        }

        public double height(int x, int y, int z) {
            if (Math.abs(x) > 40 || Math.abs(z) > 40) return -1;
            return blocks.getOrDefault(x + "," + y + "," + z, y == 63 && !lava.contains(x + "," + y + "," + z) ? 1.0 : 0.0);
        }

        public boolean danger(int x, int y, int z) {
            return lava.contains(x + "," + y + "," + z);
        }
    }

    static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
        System.out.println("OK  " + what);
    }

    /** Idzie do (tx,tz); zwraca true, gdy dojdzie, nie dotykając lawy. */
    static boolean walk(World w, Physics p, int tx, int tz) {
        PathWalker walker = new PathWalker();
        for (int tick = 0; tick < 1200; tick++) {
            if (Math.hypot(p.x - tx - 0.5, p.z - tz - 0.5) <= 1.6 && p.onGround) return true;
            if (walker.idle() && p.onGround) {
                Pathfinder.Node start = Pathfinder.standable(w, (int) Math.floor(p.x), (int) Math.floor(p.y + 0.01), (int) Math.floor(p.z));
                if (start != null) walker.setPath(Pathfinder.find(w, start, tx, tz, 0, 6000));
            }
            walker.tick(w, p);
            if (w.danger((int) Math.floor(p.x), (int) Math.floor(p.y - 0.01), (int) Math.floor(p.z))) return false;
        }
        return false;
    }

    static Physics spawn(World w) {
        Physics p = new Physics();
        p.teleport(0.5, 64, 0.5);
        for (int i = 0; i < 5; i++) p.tick(w, 0, 0, false);
        return p;
    }

    public static void main(String[] args) {
        World flat = new World();
        Physics p = spawn(flat);
        check(p.onGround && Math.abs(p.y - 64) < 1e-3, "stoi na podłodze");
        check(walk(flat, p, 15, 7), "idzie po płaskim");

        World wall = new World();
        for (int z = -10; z <= 10; z++) for (int y = 64; y <= 66; y++) wall.set(5, y, z, 1.0);
        p = spawn(wall);
        check(walk(wall, p, 10, 0), "omija ścianę");

        World step = new World();
        for (int x = 4; x <= 20; x++) for (int z = -40; z <= 40; z++) step.set(x, 64, z, 1.0);
        p = spawn(step);
        check(walk(step, p, 10, 0) && Math.abs(p.y - 65) < 0.01, "wskakuje na blok");

        World slab = new World();
        for (int x = 4; x <= 20; x++) for (int z = -40; z <= 40; z++) slab.set(x, 64, z, 0.5);
        p = spawn(slab);
        check(walk(slab, p, 10, 0) && Math.abs(p.y - 64.5) < 0.01, "wchodzi na półblok");

        World river = new World();
        for (int x = 4; x <= 7; x++) for (int z = -10; z <= 10; z++) river.lava.add(x + ",63," + z);
        p = spawn(river);
        check(walk(river, p, 12, 0), "omija lawę");

        World closed = new World();
        for (int z = -40; z <= 40; z++) for (int y = 64; y <= 67; y++) closed.set(5, y, z, 1.0);
        p = spawn(closed);
        check(!walk(closed, p, 10, 0) && p.x < 5, "nie przechodzi przez ścianę bez przejścia");

        PatrolManager patrol = new PatrolManager();
        patrol.setCenter(100, -50, 0, 200);
        int[] t = patrol.target(200);
        check(Math.abs(Math.hypot(t[0] - 100, t[1] + 50) - 200) < 2, "cel patrolu leży na okręgu");

        MapManager map = new MapManager();
        MapManager.Point a = new MapManager.Point("s", "nether", "chest", 1, 64, 1, 0, "a", 0);
        check(map.add(a) && !map.add(a), "mapa nie dubluje punktów");

        String n = Nicks.random();
        check(n.length() == 16 && Nicks.valid(n) && !Nicks.valid("3298t0hh2g38fd6hgb2"), "nick ma 16 znaków");
        System.out.println("WSZYSTKIE TESTY ZALICZONE");
    }
}
