package pl.netherscout.core;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.fluid.Fluids;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** Client-side ERROR sequence using normal server-authoritative item interactions. */
public final class ErrorTrap {
    private enum Phase { IDLE, PLACE_WATER, WAIT_WATER, PICK_UP_WATER, WAIT_EMPTY, PLACE_COBWEB, WAIT_COBWEB }
    private static boolean enabled;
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

    /** Intercept the actual block-use callback; vanilla may consume key presses before END_CLIENT_TICK. */
    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (!enabled || !world.isClient() || hand != Hand.MAIN_HAND || player != client.player
                    || client.currentScreen != null || client.interactionManager == null) {
                return ActionResult.PASS;
            }
            // Do not swallow subsequent vanilla clicks while the automatic sequence is waiting.
            if (phase != Phase.IDLE) return ActionResult.PASS;
            return begin(client, hit) ? ActionResult.SUCCESS : ActionResult.PASS;
        });
    }

    public static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.world == null || client.interactionManager == null
                || client.currentScreen != null) {
            if (phase != Phase.IDLE) reset();
            return;
        }

        switch (phase) {
            case PLACE_WATER -> {
                selectLocalSlot(client, waterHotbar);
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
                BlockHitResult waterHit = new BlockHitResult(Vec3d.ofCenter(targetPos).add(0.0, 0.5, 0.0), Direction.UP, targetPos, false);
                selectLocalSlot(client, waterHotbar);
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
                    selectLocalSlot(client, webHotbar);
                    client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, clickedFace);
                    client.player.swingHand(Hand.MAIN_HAND);
                    waitTicks = 0;
                    phase = Phase.WAIT_COBWEB;
                } else {
                    finish(client);
                }
            }
            case WAIT_COBWEB -> {
                if (client.world.getBlockState(targetPos).isOf(Blocks.COBWEB)) finish(client);
                else if (++waitTicks > 30) finish(client);
            }
            case IDLE -> { }
        }
    }

    private static boolean begin(MinecraftClient client, BlockHitResult hit) {
        BlockPos placePos = hit.getBlockPos().offset(hit.getSide());
        if (!client.world.getBlockState(placePos).isAir()) return false;

        int water = findSlot(client, Items.WATER_BUCKET);
        int web = findSlot(client, Items.COBWEB);
        if (water < 0 || web < 0) return false;

        originalSelected = client.player.getInventory().getSelectedSlot();
        waterHotbar = water < 9 && water != originalSelected ? water : firstHotbarExcept(originalSelected, web < 9 ? web : -1);
        webHotbar = web < 9 && web != originalSelected && web != waterHotbar ? web : firstHotbarExcept(originalSelected, waterHotbar);
        if (waterHotbar < 0 || webHotbar < 0 || waterHotbar == webHotbar) return false;

        waterSource = water;
        webSource = web;
        waterMoved = water != waterHotbar;
        webMoved = web != webHotbar;
        if (waterMoved) swap(client, water, waterHotbar);
        if (webMoved) swap(client, web, webHotbar);

        clickedFace = hit;
        targetPos = placePos;
        waitTicks = 0;
        phase = Phase.PLACE_WATER;
        return true;
    }

    private static int firstHotbarExcept(int excludedA, int excludedB) {
        for (int i = 0; i < 9; i++) if (i != excludedA && i != excludedB) return i;
        return -1;
    }

    private static int findSlot(MinecraftClient client, Item item) {
        for (int i = 0; i < 36; i++) if (client.player.getInventory().getStack(i).isOf(item)) return i;
        return -1;
    }

    private static void selectLocalSlot(MinecraftClient client, int slot) {
        client.player.getInventory().setSelectedSlot(slot);
        if (client.getNetworkHandler() != null) client.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
    }

    private static void swap(MinecraftClient client, int inventorySlot, int hotbarButton) {
        client.interactionManager.clickSlot(client.player.playerScreenHandler.syncId,
                inventorySlot, hotbarButton, SlotActionType.SWAP, client.player);
    }

    private static void finish(MinecraftClient client) {
        if (client.player != null && client.interactionManager != null) {
            client.player.getInventory().setSelectedSlot(originalSelected);
            if (webMoved) swap(client, webSource, webHotbar);
            if (waterMoved) swap(client, waterSource, waterHotbar);
            client.player.getInventory().setSelectedSlot(originalSelected);
            if (client.getNetworkHandler() != null) {
                client.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(originalSelected));
            }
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
