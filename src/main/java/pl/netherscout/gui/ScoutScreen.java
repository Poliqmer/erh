package pl.netherscout.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import pl.netherscout.bot.BotClient;
import pl.netherscout.bot.BotManager;
import pl.netherscout.config.ConfigManager;
import pl.netherscout.core.TunnelRadar;
import pl.netherscout.core.FastPlace;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** Główny panel NetherScout. */
public final class ScoutScreen extends Screen {
    private static final int TOP = 158;
    private final BotManager manager;
    private final List<Skin> skins = new ArrayList<>();
    private long openedAt;
    private record Skin(int x, int y, int w, String label) {}

    public ScoutScreen(BotManager manager) {
        super(Text.literal("NetherScout"));
        this.manager = manager;
    }

    private int left() { return Math.max(8, width / 2 - 265); }

    @Override
    protected void init() {
        skins.clear();
        openedAt = System.currentTimeMillis();
        ConfigManager.Settings s = manager.settings();
        int l = left();
        field(l + 54, 35, 175, s.server, 128, v -> s.server = v.strip());
        number(l + 292, 35, 55, s.radius, 16, 5000, v -> s.radius = v);
        number(l + 405, 35, 48, s.preferredY, 0, 255, v -> s.preferredY = v);
        field(l + 54, 64, 120, s.kitCommand, 64, v -> s.kitCommand = v.strip().replaceFirst("^/", ""));
        number(l + 292, 64, 55, s.hungerThreshold, 1, 19, v -> s.hungerThreshold = v);
        field(l + 405, 64, 120, s.joinCommand, 128, v -> s.joinCommand = v.strip().replaceFirst("^/", ""));

        button(l, 94, 88, "START ALL", b -> manager.startAll());
        button(l + 94, 94, 88, "STOP ALL", b -> manager.stopAll());
        button(l + 188, 94, 118, "AUTO-CHÓD: " + onOff(s.autoWalk), b -> {
            s.autoWalk = !s.autoWalk; manager.config.save(); rebuildButtons();
        });
        button(l + 312, 94, 100, "JEDZENIE: " + onOff(s.autoEat), b -> {
            s.autoEat = !s.autoEat; manager.config.save(); rebuildButtons();
        });
        button(l + 418, 94, 104, "MAPA", b -> client.setScreen(new MapScreen(manager, this)));

        button(l, 122, 166, "TUNELE: " + onOff(TunnelRadar.tunnelsEnabled()), b -> {
            TunnelRadar.setTunnelsEnabled(!TunnelRadar.tunnelsEnabled()); rebuildButtons();
        });
        button(l + 174, 122, 166, "TRACERY: " + onOff(TunnelRadar.tracersEnabled()), b -> {
            TunnelRadar.setTracersEnabled(!TunnelRadar.tracersEnabled()); rebuildButtons();
        });
        button(l + 348, 122, 174, "FASTPLACE: " + onOff(FastPlace.enabled()), b -> {
            FastPlace.setEnabled(!FastPlace.enabled()); rebuildButtons();
        });

        for (BotClient bot : manager.bots()) {
            int y = TOP + bot.index * 31;
            button(l + 290, y - 2, 46, bot.patrolling() ? "PAUZA" : "CHÓD", b -> {
                manager.togglePatrol(bot); rebuildButtons();
            });
            button(l + 340, y - 2, 40, "START", b -> manager.start(bot));
            button(l + 384, y - 2, 40, "STOP", b -> manager.stop(bot));
            button(l + 428, y - 2, 48, "STER", b -> client.setScreen(new BotViewScreen(manager, bot, this)));
            button(l + 480, y - 2, 48, "KONS.", b -> client.setScreen(new ConsoleScreen(manager, bot, this)));
        }
    }

    private void rebuildButtons() { clearChildren(); init(); }
    private static String onOff(boolean b) { return b ? "WŁ" : "WYŁ"; }

    private void button(int x, int y, int w, String label, ButtonWidget.PressAction action) {
        skins.add(new Skin(x, y, w, label));
        addDrawableChild(ButtonWidget.builder(Text.literal(label), action).dimensions(x, y, w, 22).build());
    }

    private void field(int x, int y, int w, String value, int max, java.util.function.Consumer<String> change) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, 19, Text.empty());
        f.setMaxLength(max); f.setText(value); f.setChangedListener(change); addDrawableChild(f);
    }

    private void number(int x, int y, int w, int value, int min, int max, IntConsumer change) {
        field(x, y, w, Integer.toString(value), 5, text -> {
            try { int v = Integer.parseInt(text.strip()); if (v >= min && v <= max) change.accept(v); }
            catch (NumberFormatException ignored) {}
        });
    }

    private void drawSkin(DrawContext ctx, Skin s, int mx, int my) {
        boolean hover = mx >= s.x && mx < s.x + s.w && my >= s.y && my < s.y + 22;
        int fill = hover ? 0xFF34485A : 0xFF202C3A;
        ctx.fill(s.x + 2, s.y, s.x + s.w - 2, s.y + 22, fill);
        ctx.fill(s.x, s.y + 3, s.x + s.w, s.y + 19, fill);
        ctx.fill(s.x + 5, s.y + 1, s.x + s.w - 5, s.y + 2, hover ? 0xFFFFA477 : 0xFF526477);
        ctx.drawCenteredTextWithShadow(textRenderer, s.label, s.x + s.w / 2, s.y + 7, 0xFFF4F7FB);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xA9000710);
        int l = left(), right = l + 540, bottom = TOP + 6 * 31 + 18;
        ctx.fill(l - 12, 12, right + 12, bottom, 0xF0111B28);
        ctx.fill(l - 8, 8, right + 8, bottom - 4, 0xF0111B28);
        ctx.fill(l + 4, 12, right - 4, 15, 0xFFFF805C);
        long now = System.currentTimeMillis() - openedAt;
        for (int i = 0; i < 30; i++) {
            int px = l + 8 + Math.floorMod(i * 83 + (int)(now / (38 + i % 4)), 520);
            int py = 20 + (int)((Math.sin(i * 1.7 + now * .001) + 1) * (bottom - 35) / 2);
            ctx.fill(px, py, px + 2, py + 2, 0x447ABAD0);
        }
        ctx.drawCenteredTextWithShadow(textRenderer, "NETHER SCOUT", width / 2, 19, 0xFFFF956F);
        ctx.drawCenteredTextWithShadow(textRenderer, "BOT CONTROL CENTER  /  6 UNITS", width / 2, 31, 0xFF9FB2C8);
        label(ctx, "SERWER", l, 40); label(ctx, "PROMIEŃ", l + 238, 40); label(ctx, "WYS. Y", l + 350, 40);
        label(ctx, "KOMENDA KIT", l, 69); label(ctx, "JEDZ PRZY", l + 238, 69); label(ctx, "PO WEJŚCIU", l + 350, 69);
        ctx.drawTextWithShadow(textRenderer, "BOT", l + 17, 151, 0xFF7F94AA);
        ctx.drawTextWithShadow(textRenderer, "STATUS", l + 112, 151, 0xFF7F94AA);
        ctx.drawTextWithShadow(textRenderer, "ZDROWIE / GŁÓD", l + 190, 151, 0xFF7F94AA);
        ctx.drawTextWithShadow(textRenderer, "AKCJE", l + 390, 151, 0xFF7F94AA);
        for (BotClient bot : manager.bots()) {
            int y = TOP + bot.index * 31;
            int color = switch (bot.status()) {
                case ONLINE -> 0xFF55E6A5; case CONNECTING -> 0xFFFFD166;
                case DEAD -> 0xFFFF657A; case OFFLINE -> 0xFF8A96A8;
            };
            ctx.fill(l + 8, y - 1, right - 8, y + 26, 0x66324458);
            ctx.fill(l + 8, y - 1, l + 11, y + 26, MapScreen.color(bot.index));
            ctx.fill(l + 20, y + 5, l + 25, y + 10, color);
            ctx.drawTextWithShadow(textRenderer, bot.nick(), l + 32, y + 2, 0xFFF2F5FA);
            ctx.drawTextWithShadow(textRenderer, bot.status().name(), l + 112, y + 2, color);
            ctx.drawTextWithShadow(textRenderer, String.format("HP %.0f  FOOD %d", bot.health(), bot.food()), l + 190, y + 2, 0xFFD4DCE7);
            ctx.drawTextWithShadow(textRenderer, String.format("XYZ %.0f %.0f %.0f", bot.x(), bot.y(), bot.z()), l + 32, y + 14, 0xFF91A4B8);
        }
        super.render(ctx, mouseX, mouseY, delta);
        for (Skin s : skins) drawSkin(ctx, s, mouseX, mouseY);
    }

    private void label(DrawContext ctx, String text, int x, int y) { ctx.drawTextWithShadow(textRenderer, text, x, y, 0xFFB9C5D4); }
    @Override public void removed() { manager.config.save(); }
    @Override public boolean shouldPause() { return false; }
}