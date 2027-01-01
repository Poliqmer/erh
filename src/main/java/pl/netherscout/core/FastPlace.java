package pl.netherscout.core;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.BlockItem;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;

/**
 * Client-side fast placement helper. It requests a block interaction once per client tick
 * while the use key is held; server-side placement rules and rate limits remain authoritative.
 */
public final class FastPlace {
    private static boolean enabled;

    private FastPlace() {}

    public static boolean enabled() { return enabled; }
    public static void setEnabled(boolean value) { enabled = value; }

    public static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.world == null
                || client.interactionManager == null || client.currentScreen != null
                || !client.options.useKey.isPressed()) return;
        if (!(client.crosshairTarget instanceof BlockHitResult hit)) return;
        if (!(client.player.getMainHandStack().getItem() instanceof BlockItem)) return;

        ActionResult result = client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, hit);
        if (result.isAccepted()) client.player.swingHand(Hand.MAIN_HAND);
    }
}
