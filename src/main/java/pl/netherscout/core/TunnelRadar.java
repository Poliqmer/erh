package pl.netherscout.core;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

import java.util.HashSet;
import java.util.Set;

/**
 * Detects regular horizontal, descending and vertical passages in client-loaded chunks.
 * Renders through-wall outlines and player tracers through Minecraft's gizmo collector.
 */
public final class TunnelRadar {
    private static boolean enabled = false;
    private static boolean tunnelsEnabled = true;
    private static boolean tracersEnabled = true;
    private static int ticks;
    private static Set<BlockPos> walls = Set.of();

    private static final int SCAN_RADIUS = 16;
    private static final double PLAYER_TRACER_RANGE_SQUARED = 256.0 * 256.0;
    private static final DrawStyle TUNNEL_STYLE = DrawStyle.stroked(0xFFFF20E8, 2.5f);

    private TunnelRadar() {}

    public static boolean enabled() { return enabled; }
    public static boolean tunnelsEnabled() { return tunnelsEnabled; }
    public static boolean tracersEnabled() { return tracersEnabled; }
    public static void setTunnelsEnabled(boolean value) { tunnelsEnabled = value; enabled = tunnelsEnabled || tracersEnabled; }
    public static void setTracersEnabled(boolean value) { tracersEnabled = value; enabled = tunnelsEnabled || tracersEnabled; }

    public static void toggle() {
        enabled = !enabled;
        tunnelsEnabled = enabled;
        tracersEnabled = enabled;
        if (!enabled) walls = Set.of();
    }

    public static void tick(MinecraftClient client) {
        if (!enabled || !tunnelsEnabled || client.world == null || client.player == null) return;
        if (++ticks % 8 != 0) return;

        BlockPos origin = client.player.getBlockPos();
        Set<BlockPos> found = new HashSet<>();
        int minY = Math.max(client.world.getBottomY() + 2, origin.getY() - 16);
        int maxY = Math.min(client.world.getBottomY() + client.world.getHeight() - 3, origin.getY() + 10);

        for (int y = minY; y <= maxY; y++) {
            for (int x = origin.getX() - SCAN_RADIUS; x <= origin.getX() + SCAN_RADIUS; x++) {
                for (int z = origin.getZ() - SCAN_RADIUS; z <= origin.getZ() + SCAN_RADIUS; z++) {
                    if (Math.abs(x - origin.getX()) + Math.abs(z - origin.getZ()) > SCAN_RADIUS * 1.5) continue;
                    if (!air(client, x, y, z) || !air(client, x, y + 1, z)) continue;

                    if (straightTunnel(client, x, y, z, 1, 0)) {
                        addStraightWalls(client, found, x, y, z, 1, 0);
                    }
                    if (straightTunnel(client, x, y, z, 0, 1)) {
                        addStraightWalls(client, found, x, y, z, 0, 1);
                    }

                    if (descendingTunnel(client, x, y, z, 1, 0)) {
                        addDescendingWalls(client, found, x, y, z, 1, 0);
                    }
                    if (descendingTunnel(client, x, y, z, -1, 0)) {
                        addDescendingWalls(client, found, x, y, z, -1, 0);
                    }
                    if (descendingTunnel(client, x, y, z, 0, 1)) {
                        addDescendingWalls(client, found, x, y, z, 0, 1);
                    }
                    if (descendingTunnel(client, x, y, z, 0, -1)) {
                        addDescendingWalls(client, found, x, y, z, 0, -1);
                    }

                    if (verticalShaft(client, x, y, z)) {
                        addShaftWalls(client, found, x, y, z);
                    }
                }
            }
        }
        walls = Set.copyOf(found);
    }

    private static boolean air(MinecraftClient client, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        return client.world.isChunkLoaded(pos) && client.world.getBlockState(pos).isAir();
    }

    private static boolean solid(MinecraftClient client, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        return client.world.isChunkLoaded(pos) && client.world.getBlockState(pos).isOpaque();
    }

    private static boolean straightTunnel(MinecraftClient c, int x, int y, int z, int dx, int dz) {
        for (int i = 0; i < 3; i++) {
            int px = x + dx * i, pz = z + dz * i;
            if (!air(c, px, y, pz) || !air(c, px, y + 1, pz)) return false;
            if (!solid(c, px, y - 1, pz) || !solid(c, px, y + 2, pz)) return false;
            int sx = dz, sz = dx;
            if (!solid(c, px + sx, y, pz + sz) || !solid(c, px + sx, y + 1, pz + sz)
                    || !solid(c, px - sx, y, pz - sz) || !solid(c, px - sx, y + 1, pz - sz)) return false;
        }
        return true;
    }

    private static boolean descendingTunnel(MinecraftClient c, int x, int y, int z, int dx, int dz) {
        for (int i = 0; i < 3; i++) {
            int px = x + dx * i, py = y - i, pz = z + dz * i;
            if (!air(c, px, py, pz) || !air(c, px, py + 1, pz)) return false;
            if (!solid(c, px, py - 1, pz)) return false;
            int sx = dz, sz = dx;
            if (!solid(c, px + sx, py, pz + sz) || !solid(c, px + sx, py + 1, pz + sz)
                    || !solid(c, px - sx, py, pz - sz) || !solid(c, px - sx, py + 1, pz - sz)) return false;
        }
        return true;
    }

    private static boolean verticalShaft(MinecraftClient c, int x, int y, int z) {
        for (int i = 0; i < 3; i++) {
            int py = y - i;
            if (!air(c, x, py, z) || !air(c, x, py + 1, z)) return false;
            if (!solid(c, x - 1, py, z) || !solid(c, x + 1, py, z)
                    || !solid(c, x, py, z - 1) || !solid(c, x, py, z + 1)) return false;
        }
        return true;
    }

    private static void addStraightWalls(MinecraftClient c, Set<BlockPos> out,
                                         int x, int y, int z, int dx, int dz) {
        for (int i = 0; i < 3; i++) addSideWalls(c, out, x + dx * i, y, z + dz * i, dx, dz);
    }

    private static void addDescendingWalls(MinecraftClient c, Set<BlockPos> out,
                                            int x, int y, int z, int dx, int dz) {
        for (int i = 0; i < 3; i++) addSideWalls(c, out, x + dx * i, y - i, z + dz * i, dx, dz);
    }

    private static void addSideWalls(MinecraftClient c, Set<BlockPos> out,
                                     int x, int y, int z, int dx, int dz) {
        int sx = dz, sz = dx;
        for (int side : new int[]{-1, 1}) {
            int wx = x + sx * side, wz = z + sz * side;
            if (solid(c, wx, y, wz)) out.add(new BlockPos(wx, y, wz));
            if (solid(c, wx, y + 1, wz)) out.add(new BlockPos(wx, y + 1, wz));
        }
    }

    private static void addShaftWalls(MinecraftClient c, Set<BlockPos> out, int x, int y, int z) {
        for (int i = 0; i < 3; i++) {
            int py = y - i;
            addIfSolid(c, out, x - 1, py, z);
            addIfSolid(c, out, x + 1, py, z);
            addIfSolid(c, out, x, py, z - 1);
            addIfSolid(c, out, x, py, z + 1);
            addIfSolid(c, out, x - 1, py + 1, z);
            addIfSolid(c, out, x + 1, py + 1, z);
            addIfSolid(c, out, x, py + 1, z - 1);
            addIfSolid(c, out, x, py + 1, z + 1);
        }
    }

    private static void addIfSolid(MinecraftClient c, Set<BlockPos> out, int x, int y, int z) {
        if (solid(c, x, y, z)) out.add(new BlockPos(x, y, z));
    }

    public static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!enabled || client.world == null || client.player == null) return;


        // The 1.21.11 gizmo API exposes ignoreOcclusion(), which explicitly disables
        // occlusion for these debug primitives instead of relying on a custom layer.
        try (var ignored = client.worldRenderer.startDrawingGizmos()) {
            if (tunnelsEnabled) for (BlockPos pos : walls) {
                GizmoDrawing.box(pos, TUNNEL_STYLE)
                        .ignoreOcclusion()
                        .withLifespan(1);
            }

            // Only entities already tracked by the client are available here.
            if (tracersEnabled) for (PlayerEntity target : client.world.getPlayers()) {
                if (target == client.player || !target.isAlive() || target.isSpectator()) continue;
                if (client.player.squaredDistanceTo(target) > PLAYER_TRACER_RANGE_SQUARED) continue;

                // Interpolate both endpoints using the render tick progress. Reading raw entity
                // positions makes the line jump once per game tick, especially while jumping.
                float tickDelta = client.getRenderTickCounter().getTickProgress(false);
                Vec3d localCenter = client.player.getLerpedPos(tickDelta)
                        .add(0.0, client.player.getHeight() * 0.5, 0.0);
                Vec3d targetCenter = target.getLerpedPos(tickDelta)
                        .add(0.0, target.getHeight() * 0.5, 0.0);
                GizmoDrawing.line(localCenter, targetCenter, 0xFFFF2020, 4.0f)
                        .ignoreOcclusion()
                        .withLifespan(1);
            }
        }
    }
}
