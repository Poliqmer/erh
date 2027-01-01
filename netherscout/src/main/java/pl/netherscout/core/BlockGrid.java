package pl.netherscout.core;

/** Widok świata używany przez pathfinding i fizykę. Nie zależy od Minecrafta. */
public interface BlockGrid {
    /** Wysokość kolizji bloku: 0 = przechodni, 1 = pełny, 1.5 = płot; -1 = niezaładowany. */
    double height(int x, int y, int z);

    /** Lawa, ogień, magma itp. */
    boolean danger(int x, int y, int z);
}
