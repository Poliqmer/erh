package pl.netherscout.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import pl.netherscout.bot.BotClient;
import pl.netherscout.bot.BotManager;
import pl.netherscout.core.MapManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Ekran sterowania w układzie split: po lewej radar 2D z danych odebranych przez boty,
 * po prawej konsola wybranego bota. To nie jest renderer 3D ani kamera pierwszoosobowa.
 */
final class BotViewScreen extends Screen {
    private final BotManager manager;
    private final BotClient bot;
    private final Screen parent;
    private TextFieldWidget command;
    private boolean forward, back, left, right, jump, sprint;
    private int scroll;
    private long openedAt;

    BotViewScreen(BotManager manager, BotClient bot, Screen parent) {
        super(Text.literal("NetherScout / " + bot.nick()));
        this.manager = manager;
        this.bot = bot;
        this.parent = parent;
    }

    @Override protected void init() {
        openedAt = System.currentTimeMillis();
        int split = Math.max(220, width * 55 / 100);
        command = new TextFieldWidget(textRenderer, split + 14, height - 43,
                Math.max(90, width - split - 112), 22, Text.empty());
        command.setMaxLength(256);
        command.setPlaceholder(Text.literal("Wpisz komendę bota..."));
        addDrawableChild(command);
        addDrawableChild(ButtonWidget.builder(Text.literal("WYŚLIJ"), b -> send())
                .dimensions(width - 88, height - 44, 76, 24).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("WRÓĆ"), b -> close())
                .dimensions(width - 88, 10, 76, 22).build());
    }

    private void send() {
        if (command != null && !command.getText().isBlank()) manager.submit(bot, command.getText());
        if (command != null) command.setText("");
        scroll = 0;
    }

    private void update() {
        float f = (forward ? 1 : 0) - (back ? 1 : 0);
        float s = (left ? -1 : 0) + (right ? 1 : 0);
        manager.manualInput(bot, f, s, jump, sprint);
    }

    @Override public boolean keyPressed(KeyInput key) {
        if (command != null && command.isFocused()) {
            if (key.isEnter()) { send(); return true; }
            return super.keyPressed(key);
        }
        switch (key.key()) {
            case GLFW.GLFW_KEY_W -> forward = true;
            case GLFW.GLFW_KEY_S -> back = true;
            case GLFW.GLFW_KEY_A -> left = true;
            case GLFW.GLFW_KEY_D -> right = true;
            case GLFW.GLFW_KEY_SPACE -> jump = true;
            case GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_RIGHT_SHIFT -> sprint = true;
            case GLFW.GLFW_KEY_ESCAPE -> { close(); return true; }
            default -> { return super.keyPressed(key); }
        }
        update();
        return true;
    }

    @Override public boolean keyReleased(KeyInput key) {
        switch (key.key()) {
            case GLFW.GLFW_KEY_W -> forward = false;
            case GLFW.GLFW_KEY_S -> back = false;
            case GLFW.GLFW_KEY_A -> left = false;
            case GLFW.GLFW_KEY_D -> right = false;
            case GLFW.GLFW_KEY_SPACE -> jump = false;
            case GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_RIGHT_SHIFT -> sprint = false;
            default -> { return super.keyReleased(key); }
        }
        update();
        return true;
    }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        int split = width * 55 / 100;
        if (mouseX >= split) scroll = Math.max(0, scroll + (int)Math.signum(vertical) * 3);
        return true;
    }

    @Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int split = Math.max(220, width * 55 / 100);
        ctx.fill(0, 0, width, height, 0xFF080E17);
        ctx.fill(8, 8, split - 6, height - 8, 0xFF111C2A);
        ctx.fill(split + 2, 8, width - 8, height - 8, 0xFF111C2A);
        ctx.fill(16, 12, split - 14, 15, 0xFFFF805C);
        ctx.fill(split + 10, 12, width - 16, 15, 0xFF65C7B0);

        ctx.drawTextWithShadow(textRenderer, "RADAR / " + bot.nick(), 18, 22, 0xFFFF956F);
        ctx.drawTextWithShadow(textRenderer, bot.status() + "  ·  " + bot.dimension(), 18, 36, 0xFF9FB2C8);
        ctx.drawTextWithShadow(textRenderer, String.format("X %.1f   Y %.1f   Z %.1f", bot.x(), bot.y(), bot.z()),
                18, 49, 0xFFE0E8F2);

        int mapL = 18, mapT = 68, mapR = split - 16, mapB = height - 58;
        ctx.fill(mapL, mapT, mapR, mapB, 0xFF09121C);
        ctx.enableScissor(mapL, mapT, mapR, mapB);
        int cell = 24;
        double span = Math.max(48, Math.min(mapR - mapL, mapB - mapT) * 1.7);
        double pixelsPerBlock = Math.min((mapR - mapL) / span, (mapB - mapT) / span);
        double centerX = bot.x(), centerZ = bot.z();
        int cx = (mapL + mapR) / 2, cy = (mapT + mapB) / 2;
        for (int gx = mapL; gx < mapR; gx += cell) ctx.fill(gx, mapT, gx + 1, mapB, 0x223A536A);
        for (int gy = mapT; gy < mapB; gy += cell) ctx.fill(mapL, gy, mapR, gy + 1, 0x223A536A);

        for (MapManager.Point p : manager.map.all()) {
            if (!p.server().equals(manager.settings().server) || !p.dimension().equals(bot.dimension())) continue;
            int px = cx + (int)((p.x() - centerX) * pixelsPerBlock);
            int py = cy + (int)((p.z() - centerZ) * pixelsPerBlock);
            if (px >= mapL && px < mapR && py >= mapT && py < mapB) {
                int c = MapScreen.color(p.bot());
                ctx.fill(px - 2, py - 2, px + 3, py + 3, c);
            }
        }
        int bx = cx, by = cy;
        ctx.fill(bx - 6, by - 2, bx + 7, by + 3, 0xFFFF956F);
        ctx.fill(bx - 2, by - 6, bx + 3, by + 7, 0xFFFF956F);
        ctx.disableScissor();
        ctx.drawTextWithShadow(textRenderer, "B" + (bot.index + 1) + " = WYBRANY BOT", 18, height - 48, 0xFFFF956F);
        ctx.drawTextWithShadow(textRenderer, "WASD: ruch   SPACE: skok   SHIFT: sprint", 18, height - 35, 0xFFB7C5D6);
        ctx.drawTextWithShadow(textRenderer, "Radar 2D z odebranych punktów (nie obraz 3D)", 18, height - 22, 0xFF8296AB);

        int right = split + 14;
        ctx.drawTextWithShadow(textRenderer, "KONSOLA BOTA", right, 23, 0xFF65C7B0);
        ctx.drawTextWithShadow(textRenderer, "Kliknij pole na dole, wpisz komendę i ENTER", right, 39, 0xFF9FB2C8);
        int logTop = 58, logBottom = height - 57;
        ctx.fill(right - 4, logTop, width - 18, logBottom, 0xFF09121C);
        List<OrderedText> lines = new ArrayList<>();
        for (String entry : bot.console()) lines.addAll(textRenderer.wrapLines(Text.literal(entry), Math.max(80, width - split - 48)));
        int visible = Math.max(1, (logBottom - logTop - 12) / 11);
        scroll = Math.min(scroll, Math.max(0, lines.size() - visible));
        int from = Math.max(0, lines.size() - visible - scroll);
        int y = logTop + 8;
        for (int i = from; i < Math.min(lines.size(), from + visible); i++, y += 11)
            ctx.drawTextWithShadow(textRenderer, lines.get(i), right + 3, y, 0xFFE0E8F2);
        super.render(ctx, mouseX, mouseY, delta);
        // Custom painted button face over the standard hit target.
        ctx.fill(width - 88, 10, width - 12, 32, mouseX >= width - 88 && mouseY >= 10 && mouseY <= 32 ? 0xFF3B5064 : 0xFF243448);
        ctx.drawCenteredTextWithShadow(textRenderer, "WRÓĆ", width - 50, 17, 0xFFF4F7FB);
        ctx.fill(width - 88, height - 44, width - 12, height - 20, 0xFF285A55);
        ctx.drawCenteredTextWithShadow(textRenderer, "WYŚLIJ", width - 50, height - 36, 0xFFF4F7FB);
    }

    @Override public void close() {
        forward = back = left = right = jump = sprint = false;
        update();
        client.setScreen(parent);
    }

    @Override public boolean shouldPause() { return false; }
}