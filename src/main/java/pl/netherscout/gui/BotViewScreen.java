package pl.netherscout.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import pl.netherscout.bot.BotClient;
import pl.netherscout.bot.BotManager;

final class BotViewScreen extends Screen {
    private final BotManager manager;
    private final BotClient bot;
    private final Screen parent;
    private boolean forward, back, left, right, jump, sprint;

    BotViewScreen(BotManager manager, BotClient bot, Screen parent) {
        super(Text.literal("Sterowanie " + bot.nick()));
        this.manager = manager; this.bot = bot; this.parent = parent;
    }

    @Override protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal("KONSOLA"), b -> client.setScreen(new ConsoleScreen(manager, bot, this)))
                .dimensions(width / 2 - 145, height / 2 + 95, 90, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("POWRÓT"), b -> close())
                .dimensions(width / 2 + 55, height / 2 + 95, 90, 22).build());
    }

    private void update() {
        float f = (forward ? 1 : 0) - (back ? 1 : 0);
        float s = (left ? -1 : 0) + (right ? 1 : 0);
        manager.manualInput(bot, f, s, jump, sprint);
    }

    @Override public boolean keyPressed(KeyInput key) {
        switch (key.key()) {
            case GLFW.GLFW_KEY_W -> forward = true; case GLFW.GLFW_KEY_S -> back = true;
            case GLFW.GLFW_KEY_A -> left = true; case GLFW.GLFW_KEY_D -> right = true;
            case GLFW.GLFW_KEY_SPACE -> jump = true;
            case GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_RIGHT_SHIFT -> sprint = true;
            case GLFW.GLFW_KEY_ESCAPE -> { close(); return true; }
            default -> { return super.keyPressed(key); }
        }
        update(); return true;
    }

    @Override public boolean keyReleased(KeyInput key) {
        switch (key.key()) {
            case GLFW.GLFW_KEY_W -> forward = false; case GLFW.GLFW_KEY_S -> back = false;
            case GLFW.GLFW_KEY_A -> left = false; case GLFW.GLFW_KEY_D -> right = false;
            case GLFW.GLFW_KEY_SPACE -> jump = false;
            case GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_RIGHT_SHIFT -> sprint = false;
            default -> { return super.keyReleased(key); }
        }
        update(); return true;
    }

    @Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xC9000710);
        int l = width / 2 - 220, t = height / 2 - 125;
        ctx.fill(l + 6, t, l + 434, t + 246, 0xF0111B28);
        ctx.fill(l, t + 6, l + 440, t + 240, 0xF0111B28);
        ctx.fill(l + 14, t + 12, l + 426, t + 15, 0xFFFF805C);
        ctx.drawCenteredTextWithShadow(textRenderer, "ZDALNE STEROWANIE  /  " + bot.nick(), width / 2, t + 28, 0xFFFF956F);
        ctx.drawCenteredTextWithShadow(textRenderer, "WASD  RUCH     SPACE  SKOK     SHIFT  SPRINT", width / 2, t + 55, 0xFFE4EAF2);
        ctx.drawCenteredTextWithShadow(textRenderer, bot.status() + "   ·   XYZ " + String.format("%.1f / %.1f / %.1f", bot.x(), bot.y(), bot.z()), width / 2, t + 82, 0xFF71D6B0);
        ctx.drawCenteredTextWithShadow(textRenderer, "STEROWANIE RUCHEM", width / 2, t + 115, 0xFF9FB2C8);
        drawKey(ctx, width / 2 - 13, t + 132, "W", forward);
        drawKey(ctx, width / 2 - 40, t + 159, "A", left);
        drawKey(ctx, width / 2 - 13, t + 159, "S", back);
        drawKey(ctx, width / 2 + 14, t + 159, "D", right);
        drawKey(ctx, width / 2 + 70, t + 159, "SPACE", jump);
        ctx.drawCenteredTextWithShadow(textRenderer, "To nie jest podgląd 3D — bot działa jako osobne połączenie.", width / 2, t + 194, 0xFFFFC56E);
        super.render(ctx, mouseX, mouseY, delta);
    }

    private void drawKey(DrawContext ctx, int x, int y, String text, boolean active) {
        int c = active ? 0xFF276A59 : 0xFF263648;
        ctx.fill(x + 2, y, x + 25, y + 22, c);
        ctx.fill(x, y + 2, x + 27, y + 20, c);
        ctx.drawCenteredTextWithShadow(textRenderer, text, x + 13, y + 7, 0xFFF4F7FB);
    }

    @Override public void close() {
        forward = back = left = right = jump = sprint = false;
        update(); client.setScreen(parent);
    }
    @Override public boolean shouldPause() { return false; }
}