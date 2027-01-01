package pl.netherscout.bot;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.EmptyBlockView;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Właściwości stanów bloków brane z rejestru Minecrafta (ta sama wersja co serwer). */
final class BlockInfo {
    record Info(double height, boolean danger, String interesting) {}

    private static final Set<String> DANGER = Set.of("lava", "fire", "soul_fire", "magma_block", "cactus",
            "powder_snow", "campfire", "soul_campfire", "nether_portal", "sweet_berry_bush", "cobweb",
            "wither_rose", "water");
    private static final Set<String> INTERESTING = Set.of("chest", "trapped_chest", "ender_chest", "barrel",
            "spawner", "nether_portal", "crafting_table", "furnace", "anvil", "beacon", "respawn_anchor");
    private static final ConcurrentHashMap<Integer, Info> CACHE = new ConcurrentHashMap<>();

    private BlockInfo() {}

    static Info of(int stateId) {
        return CACHE.computeIfAbsent(stateId, BlockInfo::compute);
    }

    private static Info compute(int id) {
        BlockState state = Block.getStateFromRawId(id);
        String name = Registries.BLOCK.getId(state.getBlock()).getPath();
        double height = 1;
        try {
            VoxelShape shape = state.getCollisionShape(EmptyBlockView.INSTANCE, BlockPos.ORIGIN);
            height = shape.isEmpty() ? 0 : shape.getMax(Direction.Axis.Y);
        } catch (RuntimeException e) {
            // blok, którego kształt zależy od świata: traktujemy jak pełny
        }
        String interesting = INTERESTING.contains(name) ? name
                : name.endsWith("shulker_box") ? "shulker_box" : null;
        return new Info(height, DANGER.contains(name), interesting);
    }
}
