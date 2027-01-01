package pl.netherscout.core;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Client-side water-to-cobweb sequence. Uses ordinary block interactions;
 * the server remains authoritative over item use, placement and interaction limits.
 */
public final class ErrorTrap {
    private enum Phase { IDLE, PLACE_WATER, WAIT_WATER, PICK_UP_WATER, WAIT_EMPTY, PLACE_COBWEB }
    private static boolean enabled;
    private static Phase phase = Phase.IDLE;
    private static BlockHitResult clickedFace;
    private static BlockPos targetPos;
    private static int waterSlot, bucketSlot, cobwebSlot, waitTicks;

    private ErrorTrap() {}

    public static boolean enabled() { return enabled; }
    public static void setEnabled(boolean value) {
        enabled = value;
        if (!value) reset();
    }

    public static void register() {
        UseBlockCallback.EVENT.register(ErrorTrap::onUseBlock);
    }

    private static ActionResult onUseBlock(PlayerEntity player, World world, Hand hand, BlockHitResult hit) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!enabled || !world.isClient() || hand != Hand.MAIN_HAND || player != client.player
                || client.player == null || phase != Phase.IDLE) return ActionResult.PASS;

        BlockPos placePos = hit.getBlockPos().offset(hit.getSide());
        if (!client.world.getBlockState(placePos).isAir()) return ActionResult.PASS;

        int water = findHotbarSlot(client, Items.WATER_BUCKET);
        int bucket = findHotbarSlot(client, Items.BUCKET);
        int cobweb = findHotbarSlot(client, Items.COBWEB);
        if (water < 0 || bucket < 0 || cobweb < 0) return ActionResult.PASS;

        clickedFace = hit;
        targetPos = placePos;
        waterSlot = water;
        bucketSlot = bucket;
        cobwebSlot = cobweb;
        waitTicks = 0;
        phase = Phase.PLACE_WATER;
        return ActionResult.SUCCESS;
    }

    private static int findHotbarSlot(MinecraftClient client, net.minecraft.item.Item item) {
        for (int i = 0; i < 9; i++) {
            if (client.player.getInventory().getStack(i).isOf(item)) return i;
        }
        return -1;
    }

    public static void tick(MinecraftClient client) {
        if (!enabled || phase == Phase.IDLE) return;
        if (client.player == null || client.world == null || client.interactionManager == null
                || client.currentScreen != null) {
            reset();
            return;
        }

        switch (phase) {
            case PLACE_WATER -> {
                client.player.getInventory().setSelectedSlot(waterSlot);
                client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, clickedFace);
                client.player.swingHand(Hand.MAIN_HAND);
                waitTicks = 0;
                phase = Phase.WAIT_WATER;
            }
            case WAIT_WATER -> {
                if (client.world.getFluidState(targetPos).isOf(Fluids.WATER)) {
                    phase = Phase.PICK_UP_WATER;
                } else if (++waitTicks > 30) reset();
            }
            case PICK_UP_WATER -> {
                client.player.getInventory().setSelectedSlot(bucketSlot);
                BlockHitResult waterHit = new BlockHitResult(Vec3d.ofCenter(targetPos),
                        Direction.UP, targetPos, false);
                client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, waterHit);
                client.player.swingHand(Hand.MAIN_HAND);
                waitTicks = 0;
                phase = Phase.WAIT_EMPTY;
            }
            case WAIT_EMPTY -> {
                if (client.world.getFluidState(targetPos).isEmpty()) {
                    phase = Phase.PLACE_COBWEB;
                } else if (++waitTicks > 30) reset();
            }
            case PLACE_COBWEB -> {
                if (client.world.getBlockState(targetPos).isAir()) {
                    client.player.getInventory().setSelectedSlot(cobwebSlot);
                    client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, clickedFace);
                    client.player.swingHand(Hand.MAIN_HAND);
                }
                reset();
            }
            case IDLE -> { }
        }
    }

    private static void reset() {
        phase = Phase.IDLE;
        clickedFace = null;
        targetPos = null;
        waitTicks = 0;
    }
}
