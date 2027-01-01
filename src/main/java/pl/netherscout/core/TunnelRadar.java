package pl.netherscout.core;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexRendering;

import java.util.HashSet;
import java.util.Set;

/**
 * Wykrywa krótkie, regularne tunele 1x2 i oznacza ich boczne ściany.
 * Analiza obejmuje wyłącznie chunki załadowane po stronie klienta.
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
        if (++ticks % 10 != 0) return;

        BlockPos origin = client.player.getBlockPos();
        Set<BlockPos> found = new HashSet<>();
        int radius = 16;
        int minY = Math.max(client.world.getBottomY() + 1, origin.getY() - 10);
        int maxY = Math.min(client.world.getBottomY() + client.world.getHeight() - 3, origin.getY() + 10);

        for (int y = minY; y <= maxY; y++) {
            for (int x = origin.getX() - radius; x <= origin.getX() + radius; x++) {
                for (int z = origin.getZ() - radius; z <= origin.getZ() + radius; z++) {
                    if (Math.abs(x - origin.getX()) + Math.abs(z - origin.getZ()) > radius * 1.5) continue;
                    if (!air(client, x, y, z) || !air(client, x, y + 1, z)) continue;

                    // Korytarz musi mieć trzy bloki długości, wysokość dwóch bloków
                    // oraz regularne, pełne ściany, podłogę i sufit.
                    if (straightTunnel(client, x, y, z, 1, 0)) {
                        addSideWalls(client, found, x, y, z, 1, 0);
                        addSideWalls(client, found, x + 1, y, z, 1, 0);
                        addSideWalls(client, found, x + 2, y, z, 1, 0);
                    }
                    if (straightTunnel(client, x, y, z, 0, 1)) {
                        addSideWalls(client, found, x, y, z, 0, 1);
                        addSideWalls(client, found, x, y, z + 1, 0, 1);
                        addSideWalls(client, found, x, y, z + 2, 0, 1);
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

    private static void addSideWalls(MinecraftClient c, Set<BlockPos> out,
                                     int x, int y, int z, int dx, int dz) {
        int sx = dz, sz = dx;
        for (int side : new int[]{-1, 1}) {
            int wx = x + sx * side, wz = z + sz * side;
            if (solid(c, wx, y, wz)) out.add(new BlockPos(wx, y, wz));
            if (solid(c, wx, y + 1, wz)) out.add(new BlockPos(wx, y + 1, wz));
        }
    }

    public static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!enabled || client.world == null || client.player == null || walls.isEmpty()) return;
        if (context.matrices() == null || context.consumers() == null) return;

        var camera = client.gameRenderer.getCamera().getCameraPos();
        MatrixStack matrices = context.matrices();
        VertexConsumer lines = context.consumers().getBuffer(RenderLayers.lines());
        matrices.push();
        matrices.translate(-camera.x, -camera.y, -camera.z);
        for (BlockPos pos : walls) {
            VertexRendering.drawOutline(matrices, lines, VoxelShapes.fullCube(),
                    pos.getX(), pos.getY(), pos.getZ(), 0xCCB45CFF, 2.0f);
        }
        matrices.pop();
    }
}
