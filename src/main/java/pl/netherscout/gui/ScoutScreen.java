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

/** Główny panel NetherScout. */
public final class ScoutScreen extends Screen {
    private static final int TOP = 116;
    private final BotManager manager;
    private long openedAt;

    public ScoutScreen(BotManager manager) {
        super(Text.literal("NetherScout"));
        this.manager = manager;
    }

    private int left() {
        return Math.max(8, width / 2 - 245);
    }

    @Override
    protected void init() {
        openedAt = System.currentTimeMillis();
        ConfigManager.Settings s = manager.settings();
        int l = left();

        field(l + 54, 31, 160, s.server, 128, v -> s.server = v.strip());
        number(l + 278, 31, 52, s.radius, 16, 5000, v -> s.radius = v);
        number(l + 385, 31, 48, s.preferredY, 0, 255, v -> s.preferredY = v);
        field(l + 54, 57, 110, s.kitCommand, 64, v -> s.kitCommand = v.strip().replaceFirst("^/", ""));
        number(l + 278, 57, 52, s.hungerThreshold, 1, 19, v -> s.hungerThreshold = v);
        field(l + 385, 57, 105, s.joinCommand, 128, v -> s.joinCommand = v.strip().replaceFirst("^/", ""));

        button(l, 84, 82, "START ALL", b -> manager.startAll());
        button(l + 88, 84, 82, "STOP ALL", b -> manager.stopAll());
        button(l + 176, 84, 116, "Auto-chód: " + onOff(s.autoWalk), b -> {
            s.autoWalk = !s.autoWalk;
            manager.config.save();
            rebuildButtons();
        });
        button(l + 298, 84, 92, "Jedzenie: " + onOff(s.autoEat), b -> {
            s.autoEat = !s.autoEat;
            manager.config.save();
            rebuildButtons();
        });
        button(l + 396, 84, 94, "Mapa", b -> client.setScreen(new MapScreen(manager, this)));

        for (BotClient bot : manager.bots()) {
            int y = TOP + bot.index * 29;
            button(l + 300, y - 2, 48, bot.patrolling() ? "PAUZA" : "CHÓD", b -> {
                manager.togglePatrol(bot);
                rebuildButtons();
            });
            button(l + 352, y - 2, 42, "START", b -> manager.start(bot));
            button(l + 398, y - 2, 38, "STOP", b -> manager.stop(bot));
            button(l + 440, y - 2, 50, "STER", b -> client.setScreen(new BotViewScreen(manager, bot, this)));
        }
    }

    private void rebuildButtons() {
        clearChildren();
        init();
    }

    private static String onOff(boolean b) { return b ? "WŁ" : "WYŁ"; }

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
                // Pole może być chwilowo puste podczas edycji.
            }
        });
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Nie polegamy na rozmytym tle Screen: przy błędach renderowania tło nie może\n        // wyglądać jak pusty ekran. Rysujemy własne, czytelne przyciemnienie.\n        ctx.fill(0, 0, width, height, 0xB8000000);
        int l = left();
        int panelLeft = l - 10;
        int panelRight = l + 500;
        int panelBottom = TOP + 6 * 29 + 10;

        // Ciemny panel z warstwami imitującymi zaokrąglone narożniki.
        ctx.fill(panelLeft + 5, 2, panelRight - 5, panelBottom, 0xE9141822);
        ctx.fill(panelLeft, 7, panelRight, panelBottom - 5, 0xE9141822);
        ctx.fill(panelLeft + 2, 4, panelRight - 2, panelBottom - 2, 0xE9141822);
        ctx.fill(panelLeft + 8, 8, panelRight - 8, 10, 0xFFFC7548);

        // Delikatne, powolne cząsteczki w tle panelu.
        long now = System.currentTimeMillis() - openedAt;
        for (int i = 0; i < 22; i++) {
            double phase = i * 2.399 + now * (0.00015 + (i % 3) * 0.00004);
            int px = panelLeft + 12 + Math.floorMod((int) (i * 47 + now / (35 + i % 5)), Math.max(1, panelRight - panelLeft - 24));
            int py = 14 + (int) ((Math.sin(phase) * 0.5 + 0.5) * (panelBottom - 24));
            ctx.fill(px, py, px + 2, py + 2, 0x557FB9D8);
        }

        ctx.drawCenteredTextWithShadow(textRenderer, "NETHER SCOUT", width / 2, 12, 0xFFFF895E);
        ctx.drawCenteredTextWithShadow(textRenderer, "6 niezależnych jednostek patrolowych", width / 2, 22, 0xFFB7C2D0);
        label(ctx, "Serwer", l, 36);
        label(ctx, "Promień", l + 222, 36);
        label(ctx, "Wys. Y", l + 340, 36);
        label(ctx, "/kit", l, 62);
        label(ctx, "Jedz przy", l + 222, 62);
        label(ctx, "Po wejściu", l + 340, 62);

        for (BotClient bot : manager.bots()) {
            int y = TOP + bot.index * 29;
            int color = switch (bot.status()) {
                case ONLINE -> 0xFF55E6A5;
                case CONNECTING -> 0xFFFFD166;
                case DEAD -> 0xFFFF657A;
                case OFFLINE -> 0xFF8A96A8;
            };
            ctx.fill(l, y - 1, l + 2, y + 23, MapScreen.color(bot.index));
            ctx.fill(l + 8, y + 2, l + 11, y + 5, color);
            ctx.drawTextWithShadow(textRenderer, bot.nick(), l + 17, y, 0xFFF2F5FA);
            ctx.drawTextWithShadow(textRenderer, bot.status().name(), l + 112, y, color);
            ctx.drawTextWithShadow(textRenderer, String.format("HP %.0f  Głód %d", bot.health(), bot.food()),
                    l + 190, y, 0xFFD4DCE7);
            ctx.drawTextWithShadow(textRenderer,
                    String.format("XYZ %.0f %.0f %.0f", bot.x(), bot.y(), bot.z()),
                    l + 17, y + 12, 0xFF8D9BAD);
            ctx.drawTextWithShadow(textRenderer, bot.patrolling() ? "PATROL" : "PAUZA",
                    l + 235, y + 12, bot.patrolling() ? 0xFF71D6B0 : 0xFFFFC56E);
        }
        super.render(ctx, mouseX, mouseY, delta);
    }

    private void label(DrawContext ctx, String text, int x, int y) {
        ctx.drawTextWithShadow(textRenderer, text, x, y, 0xFFB9C5D4);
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