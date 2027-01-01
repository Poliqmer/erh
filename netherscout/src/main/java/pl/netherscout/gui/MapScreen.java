package pl.netherscout.gui;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import pl.netherscout.bot.BotClient;
import pl.netherscout.bot.BotManager;
import pl.netherscout.core.MapManager;

/** Mapa z góry (X w prawo, Z w dół). Pokazuje tylko zebrane punkty z Netheru. */
final class MapScreen extends Screen {
    private static final int[] COLORS = {0xFFFF5555, 0xFF55FF55, 0xFF5599FF, 0xFFFFFF55, 0xFFFF55FF, 0xFF55FFFF};
    private final BotManager manager;
    private final Screen parent;
    private double centerX, centerZ, scale = 0.5; // piksele na blok
    private int filter = -1;
    private MapManager.Point selected;

    static int color(int bot) {
        return COLORS[Math.floorMod(bot, COLORS.length)];
    }

    MapScreen(BotManager manager, Screen parent) {
        super(Text.literal("Mapa"));
        this.manager = manager;
        this.parent = parent;
        for (BotClient bot : manager.bots()) {
            if (bot.status() == BotClient.Status.ONLINE) {
                centerX = bot.x();
                centerZ = bot.z();
                break;
            }
        }
    }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal("Wróć"), b -> close())
                .dimensions(width - 68, 6, 60, 20).build());
        addDrawableChild(ButtonWidget.builder(filterLabel(), b -> {
            filter = filter == 5 ? -1 : filter + 1;
            selected = null;
            b.setMessage(filterLabel());
        }).dimensions(8, 6, 110, 20).build());
    }

    private Text filterLabel() {
        return Text.literal(filter < 0 ? "Boty: wszystkie" : "Bot " + (filter + 1));
    }

    private boolean visible(MapManager.Point p) {
        return (filter < 0 || p.bot() == filter)
                && p.server().equals(manager.settings().server)
                && p.dimension().equals("the_nether");
    }

    private int sx(double x) {
        return (int) Math.round(width / 2.0 + (x - centerX) * scale);
    }

    private int sy(double z) {
        return (int) Math.round(height / 2.0 + (z - centerZ) * scale);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int top = 30, bottom = height - 18;
        ctx.fill(6, top, width - 6, bottom, 0xC0180808);
        ctx.enableScissor(6, top, width - 6, bottom);
        for (MapManager.Point p : manager.map.all()) {
            if (!visible(p)) continue;
            int x = sx(p.x()), y = sy(p.z());
            if (p.equals(selected)) ctx.fill(x - 4, y - 4, x + 5, y + 5, 0xFFFFFFFF);
            ctx.fill(x - 2, y - 2, x + 3, y + 3, color(p.bot()));
        }
        for (BotClient bot : manager.bots()) {
            if (bot.status() != BotClient.Status.ONLINE || (filter >= 0 && filter != bot.index)
                    || !bot.dimension().equals("the_nether")) continue;
            int x = sx(bot.x()), y = sy(bot.z());
            ctx.fill(x - 5, y - 1, x + 6, y + 2, color(bot.index));
            ctx.fill(x - 1, y - 5, x + 2, y + 6, color(bot.index));
            ctx.drawTextWithShadow(textRenderer, "B" + (bot.index + 1), x + 7, y - 4, color(bot.index));
        }
        ctx.disableScissor();

        String info = selected == null ? "Przeciągnij, przewiń (zoom), kliknij punkt"
                : selected.type() + "  X " + selected.x() + "  Y " + selected.y() + "  Z " + selected.z()
                + "  (bot " + (selected.bot() + 1) + ", " + selected.nick() + ")";
        ctx.drawTextWithShadow(textRenderer, info, 8, height - 13, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;
        selected = null;
        double best = 36;
        for (MapManager.Point p : manager.map.all()) {
            if (!visible(p)) continue;
            double dx = sx(p.x()) - click.x(), dy = sy(p.z()) - click.y();
            if (dx * dx + dy * dy < best) {
                best = dx * dx + dy * dy;
                selected = p;
            }
        }
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        centerX -= dx / scale;
        centerZ -= dy / scale;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scale = Math.clamp(scale * (vertical > 0 ? 1.25 : 0.8), 0.02, 8.0);
        return true;
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
