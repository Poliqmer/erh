package pl.netherscout.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import pl.netherscout.bot.BotManager;
import pl.netherscout.core.FastPlace;
import pl.netherscout.core.ErrorTrap;
import pl.netherscout.core.TunnelRadar;

/** Dedicated feature dashboard opened with Right Shift. */
public final class FeatureScreen extends Screen {
    private final BotManager manager;

    public FeatureScreen(BotManager manager) {
        super(Text.literal("NetherScout | Features"));
        this.manager = manager;
    }

    private void addToggle(int x, int y, String name, boolean active, ButtonWidget.PressAction action) {
        String label = name + "  •  " + (active ? "ON" : "OFF");
        addDrawableChild(ButtonWidget.builder(Text.literal(label), action)
                .dimensions(x, y, 250, 28).build());
    }

    private void refresh() {
        clearChildren();
        init();
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int left = cx - 125;
        addToggle(left, height / 2 - 75, "TUNNEL RADAR", TunnelRadar.tunnelsEnabled(), b -> {
            TunnelRadar.setTunnelsEnabled(!TunnelRadar.tunnelsEnabled());
            refresh();
        });
        addToggle(left, height / 2 - 38, "PLAYER TRACERS", TunnelRadar.tracersEnabled(), b -> {
            TunnelRadar.setTracersEnabled(!TunnelRadar.tracersEnabled());
            refresh();
        });
        addToggle(left, height / 2 - 1, "FASTPLACE", FastPlace.enabled(), b -> {
            FastPlace.setEnabled(!FastPlace.enabled());
            refresh();
        });
        addToggle(left, height / 2 + 36, "ERROR", ErrorTrap.enabled(), b -> {\n            ErrorTrap.setEnabled(!ErrorTrap.enabled());\n            refresh();\n        });\n        addDrawableChild(ButtonWidget.builder(Text.literal("BOT CONTROL PANEL"), b ->
                client.setScreen(new ScoutScreen(manager)))
                .dimensions(left, height / 2 + 76, 250, 24).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("CLOSE"), b -> close())
                .dimensions(left, height / 2 + 106, 250, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xE908101B);
        int left = width / 2 - 160;
        int top = height / 2 - 112;
        int right = width / 2 + 160;
        int bottom = height / 2 + 137;

        ctx.fill(left - 2, top - 2, right + 2, bottom + 2, 0xFFFF815F);
        ctx.fill(left, top, right, bottom, 0xF0142030);
        ctx.fill(left + 8, top + 8, right - 8, top + 10, 0xFF8C5CFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "NETHER SCOUT", width / 2, top + 20, 0xFFFFA078);
        ctx.drawCenteredTextWithShadow(textRenderer, "FEATURE CONTROL", width / 2, top + 34, 0xFFB7C7DA);
        ctx.drawCenteredTextWithShadow(textRenderer, "Toggle each module independently", width / 2,
                top + 48, 0xFF71869F);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() { return false; }
}
