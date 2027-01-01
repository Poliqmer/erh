package pl.netherscout.core;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.client.render.NetherScoutSeeThroughLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexRendering;

import java.util.HashSet;
import java.util.Set;

/**
 * Detects regular horizontal and descending 1x2 tunnels in client-loaded chunks.
 */
public final class TunnelRadar {
    private static boolean enabled = false;
    private static int ticks;
    private static Set<BlockPos> walls = Set.of();

    private TunnelRadar() {}

    public static boolean enabled() {
        return enabled;
    }

    public static void toggle() {
        enabled = !enabled;
        if (!enabled) walls = Set.of();
    }

    public static void tick(MinecraftClient client) {
        if (!enabled || client.world == null || client.player == null) return;
        if (++ticks % 8 != 0) return;

        BlockPos origin = client.player.getBlockPos();
        Set<BlockPos> found = new HashSet<>();
        int radius = 16;
        int minY = Math.max(client.world.getBottomY() + 2, origin.getY() - 16);
        int maxY = Math.min(client.world.getBottomY() + client.world.getHeight() - 3, origin.getY() + 10);

        for (int y = minY; y <= maxY; y++) {
            for (int x = origin.getX() - radius; x <= origin.getX() + radius; x++) {
                for (int z = origin.getZ() - radius; z <= origin.getZ() + radius; z++) {
                    if (Math.abs(x - origin.getX()) + Math.abs(z - origin.getZ()) > radius * 1.5) continue;
                    if (!air(client, x, y, z) || !air(client, x, y + 1, z)) continue;

                    if (straightTunnel(client, x, y, z, 1, 0)) {
                        addStraightWalls(client, found, x, y, z, 1, 0);
                    }
                    if (straightTunnel(client, x, y, z, 0, 1)) {
                        addStraightWalls(client, found, x, y, z, 0, 1);
                    }

                    // Stair-like tunnels descending one block per horizontal step.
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

                    // Vertical shafts are also treated as downward passages.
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
        if (!enabled || client.world == null || client.player == null || walls.isEmpty()) return;
        if (context.matrices() == null || context.consumers() == null) return;

        var camera = client.gameRenderer.getCamera().getCameraPos();
        MatrixStack matrices = context.matrices();
        // Translucent debug lines are used so the radar marks remain conspicuous
        // when they overlap other translucent world geometry.
        VertexConsumer lines = context.consumers().getBuffer(NetherScoutSeeThroughLayer.get());
        matrices.push();
        matrices.translate(-camera.x, -camera.y, -camera.z);
        for (BlockPos pos : walls) {
            // Bright outer magenta stroke plus a narrower near-white core.
            VertexRendering.drawOutline(matrices, lines, VoxelShapes.fullCube(),
                    pos.getX(), pos.getY(), pos.getZ(), 0xFFFF20E8, 4.0f);
            VertexRendering.drawOutline(matrices, lines, VoxelShapes.fullCube(),
                    pos.getX(), pos.getY(), pos.getZ(), 0xFFFFFFFF, 2.0f);
        }
        matrices.pop();
    }
}
