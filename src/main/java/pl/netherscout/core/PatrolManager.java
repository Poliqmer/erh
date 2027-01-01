package pl.netherscout.core;

/** Punkty patrolu na okręgu wokół środka. */
public final class PatrolManager {
    private double centerX, centerZ;
    private boolean hasCenter;
    private int step;
    private int direction = 1;

    public void reset() {
        hasCenter = false;
        step = 0;
    }

    public boolean hasCenter() {
        return hasCenter;
    }

    /** Boty startują w różnych punktach i naprzemiennie patrolują w przeciwnych kierunkach. */
    public void setCenter(double x, double z, int botIndex, int radius) {
        centerX = x;
        centerZ = z;
        hasCenter = true;
        int count = steps(radius);
        step = botIndex * count / 6;
        direction = (botIndex % 2 == 0) ? 1 : -1;
    }

    private static int steps(int radius) {
        return Math.max(8, (int) (2 * Math.PI * radius / 24));
    }

    public int[] target(int radius) {
        int count = steps(radius);
        double angle = 2 * Math.PI * Math.floorMod(step, count) / count;
        return new int[] {
            (int) Math.floor(centerX + radius * Math.cos(angle)),
            (int) Math.floor(centerZ + radius * Math.sin(angle))
        };
    }

    public void advance() {
        step += direction;
    }
}