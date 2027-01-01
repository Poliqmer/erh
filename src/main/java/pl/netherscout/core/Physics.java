package pl.netherscout.core;

/** Uproszczona fizyka chodzenia gracza (grawitacja, skok, kolizje, stopnie). */
public final class Physics {
    public static final double WALK_SPEED = 0.215;
    private static final double HALF = 0.3, TALL = 1.8, STEP = 0.6, EPS = 1.0E-7;

    public double x, y, z, vy;
    public boolean onGround, collided;

    public void teleport(double nx, double ny, double nz) {
        x = nx;
        y = ny;
        z = nz;
        vy = 0;
        onGround = false;
    }

    private static boolean hits(BlockGrid g, double px, double py, double pz) {
        for (int bx = floor(px - HALF + EPS); bx <= floor(px + HALF - EPS); bx++) {
            for (int bz = floor(pz - HALF + EPS); bz <= floor(pz + HALF - EPS); bz++) {
                for (int by = floor(py) - 1; by <= floor(py + TALL - EPS); by++) {
                    double h = g.height(bx, by, bz);
                    if (h < 0) return true; // niezaładowane traktujemy jak ścianę
                    if (h > 0 && by + h > py + EPS && by < py + TALL - EPS) return true;
                }
            }
        }
        return false;
    }

    private static int floor(double v) {
        return (int) Math.floor(v);
    }

    /** Najdalsze bezkolizyjne przesunięcie wzdłuż jednej osi. */
    private double sweep(BlockGrid g, double d, int axis) {
        if (d == 0) return 0;
        if (!hits(g, x + (axis == 0 ? d : 0), y + (axis == 1 ? d : 0), z + (axis == 2 ? d : 0))) return d;
        double lo = 0, hi = d;
        for (int i = 0; i < 20; i++) {
            double mid = (lo + hi) / 2;
            if (hits(g, x + (axis == 0 ? mid : 0), y + (axis == 1 ? mid : 0), z + (axis == 2 ? mid : 0))) hi = mid;
            else lo = mid;
        }
        return lo;
    }

    /** Jeden tick (1/20 s). dx,dz to żądany ruch poziomy. */
    public void tick(BlockGrid g, double dx, double dz, boolean jump) {
        if (g.height(floor(x), floor(y), floor(z)) < 0) return; // czekamy na chunk
        if (jump && onGround) vy = 0.42;

        double movedY = sweep(g, vy, 1);
        y += movedY;
        onGround = vy < 0 && movedY > vy + EPS;
        if (Math.abs(movedY - vy) > EPS) vy = 0;

        double startX = x, startY = y, startZ = z;
        double mx = sweep(g, dx, 0);
        x += mx;
        double mz = sweep(g, dz, 2);
        z += mz;
        collided = Math.abs(mx - dx) > 1.0E-4 || Math.abs(mz - dz) > 1.0E-4;

        if (collided && onGround) {
            double flatX = x, flatZ = z;
            x = startX;
            z = startZ;
            y += sweep(g, STEP, 1);
            x += sweep(g, dx, 0);
            z += sweep(g, dz, 2);
            y += sweep(g, -(y - startY), 1);
            if (Math.hypot(x - startX, z - startZ) <= Math.hypot(flatX - startX, flatZ - startZ) + EPS) {
                x = flatX;
                y = startY;
                z = flatZ;
            }
        }
        vy = (vy - 0.08) * 0.98;
    }
}
