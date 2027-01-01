package pl.netherscout.core;

import net.minecraft.client.MinecraftClient;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** Client-side ERROR sequence using the normal server-authoritative item interactions. */
public final class ErrorTrap {
    private enum Phase { IDLE, PLACE_WATER, WAIT_WATER, PICK_UP_WATER, WAIT_EMPTY, PLACE_COBWEB }
    private static boolean enabled;
    private static boolean useWasDown;
    private static Phase phase = Phase.IDLE;
    private static BlockHitResult clickedFace;
    private static BlockPos targetPos;
    private static int waterSource, webSource, waterHotbar, webHotbar, originalSelected, waitTicks;
    private static boolean waterMoved, webMoved;

    private ErrorTrap() {}

    public static boolean enabled() { return enabled; }
    public static void setEnabled(boolean value) {
        enabled = value;
        if (!value) reset();
    }

    /** Called once per client tick; polling the use key avoids relying on callback cancellation order. */
    public static void register() { }

    public static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.world == null || client.interactionManager == null
                || client.currentScreen != null) {
            if (phase != Phase.IDLE) reset();
            useWasDown = false;
            return;
        }

        boolean useDown = client.options.useKey.isPressed();
        if (phase == Phase.IDLE && useDown && !useWasDown && client.crosshairTarget instanceof BlockHitResult hit) {
            begin(client, hit);
        }
        useWasDown = useDown;

        switch (phase) {
            case PLACE_WATER -> {
                client.player.getInventory().setSelectedSlot(waterHotbar);
                client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, clickedFace);
                client.player.swingHand(Hand.MAIN_HAND);
                waitTicks = 0;
                phase = Phase.WAIT_WATER;
            }
            case WAIT_WATER -> {
                if (client.world.getFluidState(targetPos).isOf(Fluids.WATER)) phase = Phase.PICK_UP_WATER;
                else if (++waitTicks > 30) finish(client);
            }
            case PICK_UP_WATER -> {
                client.player.getInventory().setSelectedSlot(waterHotbar);
                BlockHitResult waterHit = new BlockHitResult(Vec3d.ofCenter(targetPos), Direction.UP, targetPos, false);
                client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, waterHit);
                client.player.swingHand(Hand.MAIN_HAND);
                waitTicks = 0;
                phase = Phase.WAIT_EMPTY;
            }
            case WAIT_EMPTY -> {
                if (client.world.getFluidState(targetPos).isEmpty()) phase = Phase.PLACE_COBWEB;
                else if (++waitTicks > 30) finish(client);
            }
            case PLACE_COBWEB -> {
                if (client.world.getBlockState(targetPos).isAir()) {
                    client.player.getInventory().setSelectedSlot(webHotbar);
                    client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, clickedFace);
                    client.player.swingHand(Hand.MAIN_HAND);
                }
                finish(client);
            }
            case IDLE -> { }
        }
    }

    private static void begin(MinecraftClient client, BlockHitResult hit) {
        BlockPos placePos = hit.getBlockPos().offset(hit.getSide());
        if (!client.world.getBlockState(placePos).isAir()) return;

        int water = findSlot(client, Items.WATER_BUCKET);
        int web = findSlot(client, Items.COBWEB);
        if (water < 0 || web < 0) return;

        originalSelected = client.player.getInventory().getSelectedSlot();
        // Keep existing hotbar items in place; only move main-inventory items into unused hotbar slots.
        waterHotbar = water < 9 ? water : firstFreeHotbar(client, -1);
        if (waterHotbar < 0) return;
        webHotbar = web < 9 ? web : firstFreeHotbar(client, waterHotbar);
        if (webHotbar < 0 || (water < 9 && web == water)) return;

        waterSource = water;
        webSource = web;
        waterMoved = water >= 9;
        webMoved = web >= 9;
        if (waterMoved) swap(client, water, waterHotbar);
        if (webMoved) swap(client, web, webHotbar);

        clickedFace = hit;
        targetPos = placePos;
        waitTicks = 0;
        phase = Phase.PLACE_WATER;
    }

    private static int firstFreeHotbar(MinecraftClient client, int excluded) {
        for (int i = 0; i < 9; i++) {
            if (i != excluded && client.player.getInventory().getStack(i).isEmpty()) return i;
        }
        return -1;
    }

    private static int findSlot(MinecraftClient client, Item item) {
        for (int i = 0; i < 36; i++) if (client.player.getInventory().getStack(i).isOf(item)) return i;
        return -1;
    }

    private static void swap(MinecraftClient client, int inventorySlot, int hotbarButton) {
        client.interactionManager.clickSlot(client.player.playerScreenHandler.syncId,
                inventorySlot, hotbarButton, SlotActionType.SWAP, client.player);
    }

    private static void finish(MinecraftClient client) {
        if (client.player != null && client.interactionManager != null) {
            if (webMoved) swap(client, webSource, webHotbar);
            if (waterMoved) swap(client, waterSource, waterHotbar);
            client.player.getInventory().setSelectedSlot(originalSelected);
        }
        reset();
    }

    private static void reset() {
        phase = Phase.IDLE;
        clickedFace = null;
        targetPos = null;
        waitTicks = 0;
        waterMoved = false;
        webMoved = false;
    }
}
