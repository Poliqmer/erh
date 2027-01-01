package pl.netherscout.core;

import java.util.List;

/** Prowadzi Physics po kolejnych węzłach ścieżki. */
public final class PathWalker {
    private List<Pathfinder.Node> path = List.of();
    private int index;
    private int stuck;
    public float yaw;

    public void setPath(List<Pathfinder.Node> newPath) {
        path = newPath;
        index = 0;
        stuck = 0;
    }

    public boolean idle() {
        return index >= path.size();
    }

    public void stop() {
        setPath(List.of());
    }

    public void tick(BlockGrid g, Physics p) {
        if (idle()) {
            p.tick(g, 0, 0, false);
            return;
        }
        Pathfinder.Node n = path.get(index);
        double dx = n.x() + 0.5 - p.x, dz = n.z() + 0.5 - p.z;
        double dist = Math.hypot(dx, dz);
        if (dist < 0.2 && Math.abs(n.feet() - p.y) < 0.6 && p.onGround) {
            index++;
            stuck = 0;
            tick(g, p);
            return;
        }
        double speed = Math.min(Physics.WALK_SPEED, dist);
        double mx = dist < 1.0E-4 ? 0 : dx / dist * speed;
        double mz = dist < 1.0E-4 ? 0 : dz / dist * speed;
        if (dist > 0.05) yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        boolean jump = n.feet() - p.y > 0.6 && dist < 1.6;
        p.tick(g, mx, mz, jump);
        if (++stuck > 60) stop(); // 3 s bez dojścia do węzła: licz ścieżkę od nowa
    }
}
