package pl.netherscout.core;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Client-side water-to-cobweb sequence. Uses normal server-authoritative interactions.
 */
public final class ErrorTrap {
    private enum Phase { IDLE, PLACE_WATER, WAIT_WATER, PICK_UP_WATER, WAIT_EMPTY, PLACE_COBWEB }
    private static boolean enabled;
    private static Phase phase = Phase.IDLE;
    private static BlockHitResult clickedFace;
    private static BlockPos targetPos;
    private static int waterSlot, cobwebSlot, waterHotbar, cobwebHotbar, originalSelected, waitTicks;
    private static boolean waterMoved, cobwebMoved;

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
        if (!enabled || !world.isClient() || hand != Hand.MAIN_HAND || client.player == null
                || player != client.player || phase != Phase.IDLE || client.interactionManager == null) {
            return ActionResult.PASS;
        }

        BlockPos placePos = hit.getBlockPos().offset(hit.getSide());
        if (!client.world.getBlockState(placePos).isAir()) return ActionResult.PASS;

        int water = findSlot(client, Items.WATER_BUCKET);
        int cobweb = findSlot(client, Items.COBWEB);
        if (water < 0 || cobweb < 0) return ActionResult.PASS;

        originalSelected = client.player.getInventory().getSelectedSlot();
        waterSlot = water;
        cobwebSlot = cobweb;
        waterHotbar = originalSelected;
        cobwebHotbar = (originalSelected + 1) % 9;
        waterMoved = water >= 9;
        cobwebMoved = cobweb >= 9;

        // Move items from the main inventory into two temporary hotbar slots.
        if (waterMoved) swapInventoryWithHotbar(client, water, waterHotbar);
        if (cobwebMoved) {
            int source = cobweb;
            int destination = cobwebHotbar;
            if (waterMoved && source == water) return ActionResult.PASS;
            swapInventoryWithHotbar(client, source, destination);
        }

        clickedFace = hit;
        targetPos = placePos;
        waitTicks = 0;
        phase = Phase.PLACE_WATER;
        return ActionResult.SUCCESS;
    }

    private static int findSlot(MinecraftClient client, Item item) {
        for (int i = 0; i < 36; i++) {
            if (client.player.getInventory().getStack(i).isOf(item)) return i;
        }
        return -1;
    }

    private static void swapInventoryWithHotbar(MinecraftClient client, int inventorySlot, int hotbarButton) {
        client.interactionManager.clickSlot(client.player.playerScreenHandler.syncId,
                inventorySlot, hotbarButton, SlotActionType.SWAP, client.player);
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
                client.player.getInventory().setSelectedSlot(waterHotbar);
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
                client.player.getInventory().setSelectedSlot(waterHotbar);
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
                    client.player.getInventory().setSelectedSlot(cobwebHotbar);
                    client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, clickedFace);
                    client.player.swingHand(Hand.MAIN_HAND);
                }
                restoreItems(client);
                reset();
            }
            case IDLE -> { }
        }
    }

    private static void restoreItems(MinecraftClient client) {
        client.player.getInventory().setSelectedSlot(originalSelected);
        if (cobwebMoved) swapInventoryWithHotbar(client, cobwebSlot, cobwebHotbar);
        if (waterMoved) swapInventoryWithHotbar(client, waterSlot, waterHotbar);
    }

    private static void reset() {
        phase = Phase.IDLE;
        clickedFace = null;
        targetPos = null;
        waitTicks = 0;
        waterMoved = false;
        cobwebMoved = false;
    }
}
