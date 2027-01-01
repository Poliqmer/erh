package pl.netherscout.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import pl.netherscout.bot.BotClient;
import pl.netherscout.bot.BotManager;
import pl.netherscout.config.ConfigManager;

import java.util.function.IntConsumer;

/** Główny panel: ustawienia i lista sześciu botów. */
public final class ScoutScreen extends Screen {
    private static final int ROW = 24, TOP = 104;
    private final BotManager manager;

    public ScoutScreen(BotManager manager) {
        super(Text.literal("NetherScout"));
        this.manager = manager;
    }

    private int left() {
        return Math.max(4, width / 2 - 230);
    }

    @Override
    protected void init() {
        ConfigManager.Settings s = manager.settings();
        int l = left();

        field(l + 45, 20, 150, s.server, 128, v -> s.server = v.strip());
        number(l + 245, 20, 45, s.radius, 16, 5000, v -> s.radius = v);
        number(l + 355, 20, 40, s.preferredY, 0, 255, v -> s.preferredY = v);
        field(l + 45, 44, 100, s.kitCommand, 64, v -> s.kitCommand = v.strip().replaceFirst("^/", ""));
        number(l + 245, 44, 45, s.hungerThreshold, 1, 19, v -> s.hungerThreshold = v);
        field(l + 355, 44, 100, s.joinCommand, 128, v -> s.joinCommand = v.strip().replaceFirst("^/", ""));

        button(l, 70, 74, "START ALL", b -> manager.startAll());
        button(l + 78, 70, 74, "STOP ALL", b -> manager.stopAll());
        button(l + 156, 70, 100, "Auto jedzenie: " + onOff(s.autoEat), b -> {
            s.autoEat = !s.autoEat;
            manager.config.save();
            clearAndInit();
        });
        button(l + 260, 70, 100, "TPA: " + onOff(s.tpaEnabled), b -> {
            manager.setTpaEnabled(!s.tpaEnabled);
            clearAndInit();
        });
        button(l + 364, 70, 91, "Mapa", b -> client.setScreen(new MapScreen(manager, this)));

        for (BotClient bot : manager.bots()) {
            int y = TOP + bot.index * ROW;
            button(l + 335, y, 38, "START", b -> manager.start(bot));
            button(l + 375, y, 34, "STOP", b -> manager.stop(bot));
            button(l + 411, y, 44, "Konsola", b -> client.setScreen(new ConsoleScreen(manager, bot, this)));
        }
    }

    private static String onOff(boolean b) {
        return b ? "WŁ" : "WYŁ";
    }

    private void button(int x, int y, int w, String label, ButtonWidget.PressAction action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), action).dimensions(x, y, w, 20).build());
    }

    private void field(int x, int y, int w, String value, int max, java.util.function.Consumer<String> change) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, 18, Text.empty());
        f.setMaxLength(max);
        f.setText(value);
        f.setChangedListener(change);
        addDrawableChild(f);
    }

    private void number(int x, int y, int w, int value, int min, int max, IntConsumer change) {
        field(x, y, w, Integer.toString(value), 5, text -> {
            try {
                int v = Integer.parseInt(text.strip());
                if (v >= min && v <= max) change.accept(v);
            } catch (NumberFormatException ignored) {
                // w trakcie pisania pole może być puste
            }
        });
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int l = left();
        ctx.drawCenteredTextWithShadow(textRenderer, "NetherScout", width / 2, 6, 0xFFFF7A45);
        label(ctx, "Serwer", l, 25);
        label(ctx, "Promień", l + 200, 25);
        label(ctx, "Wys. Y", l + 300, 25);
        label(ctx, "/kit", l, 49);
        label(ctx, "Jedz przy", l + 192, 49);
        label(ctx, "Po wejściu", l + 296, 49);

        for (BotClient bot : manager.bots()) {
            int y = TOP + bot.index * ROW;
            int color = switch (bot.status()) {
                case ONLINE -> 0xFF55FF55;
                case CONNECTING -> 0xFFFFFF55;
                case DEAD -> 0xFFFF5555;
                case OFFLINE -> 0xFFAAAAAA;
            };
            ctx.fill(l, y + 2, l + 4, y + 18, MapScreen.color(bot.index));
            ctx.drawTextWithShadow(textRenderer, bot.nick(), l + 8, y + 1, 0xFFFFFFFF);
            ctx.drawTextWithShadow(textRenderer, bot.status().name(), l + 112, y + 1, color);
            ctx.drawTextWithShadow(textRenderer, String.format("HP %.0f  Głód %d", bot.health(), bot.food()),
                    l + 185, y + 1, 0xFFFFFFFF);
            ctx.drawTextWithShadow(textRenderer,
                    String.format("XYZ %.0f %.0f %.0f  %s", bot.x(), bot.y(), bot.z(), bot.dimension()),
                    l + 8, y + 11, 0xFFBBBBBB);
        }
    }

    private void label(DrawContext ctx, String text, int x, int y) {
        ctx.drawTextWithShadow(textRenderer, text, x, y, 0xFFCCCCCC);
    }

    @Override
    public void removed() {
        manager.config.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
