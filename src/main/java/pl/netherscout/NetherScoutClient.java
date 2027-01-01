package pl.netherscout;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import pl.netherscout.bot.BotManager;
import pl.netherscout.config.ConfigManager;
import pl.netherscout.core.TunnelRadar;
import pl.netherscout.core.FastPlace;
import pl.netherscout.core.ErrorTrap;
import pl.netherscout.gui.ScoutScreen;
import pl.netherscout.gui.FeatureScreen;

public final class NetherScoutClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BotManager manager = new BotManager(new ConfigManager());
        ErrorTrap.register();
        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.netherscout.panel",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.Category.MISC));
        KeyBinding radar = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.netherscout.tunnel_radar",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, KeyBinding.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (radar.wasPressed()) TunnelRadar.toggle();
            TunnelRadar.tick(client);
            FastPlace.tick(client);
            ErrorTrap.tick(client);
            while (open.wasPressed()) {
                client.setScreen(new FeatureScreen(manager));
            }
        });
        WorldRenderEvents.END_MAIN.register(TunnelRadar::render);
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> manager.shutdown());
    }
}
