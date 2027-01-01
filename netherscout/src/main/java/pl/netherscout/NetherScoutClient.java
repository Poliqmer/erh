package pl.netherscout;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import pl.netherscout.bot.BotManager;
import pl.netherscout.config.ConfigManager;
import pl.netherscout.gui.ScoutScreen;

public final class NetherScoutClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BotManager manager = new BotManager(new ConfigManager());
        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.netherscout.panel",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new ScoutScreen(manager));
            }
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> manager.shutdown());
    }
}
