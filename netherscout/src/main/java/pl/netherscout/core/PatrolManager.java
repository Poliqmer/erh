package pl.netherscout.core;

/** Punkty patrolu na okręgu wokół środka. */
public final class PatrolManager {
    private double centerX, centerZ;
    private boolean hasCenter;
    private int step;

    public void reset() {
        hasCenter = false;
        step = 0;
    }

    public boolean hasCenter() {
        return hasCenter;
    }

    /** Start na okręgu od strony odpowiadającej numerowi bota, by boty się rozeszły. */
    public void setCenter(double x, double z, int botIndex, int radius) {
        centerX = x;
        centerZ = z;
        hasCenter = true;
        step = botIndex * steps(radius) / 6;
    }

    private static int steps(int radius) {
        return Math.max(8, (int) (2 * Math.PI * radius / 24));
    }

    public int[] target(int radius) {
        double angle = 2 * Math.PI * (step % steps(radius)) / steps(radius);
        return new int[] {
            (int) Math.floor(centerX + radius * Math.cos(angle)),
            (int) Math.floor(centerZ + radius * Math.sin(angle))
        };
    }

    public void advance() {
        step++;
    }
}
