package pl.netherscout.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import pl.netherscout.bot.BotClient;
import pl.netherscout.bot.BotManager;

/** Zdalne sterowanie ruchem wybranego bota. */
final class BotViewScreen extends Screen {
    private final BotManager manager;
    private final BotClient bot;
    private final Screen parent;
    private boolean forward, back, left, right, jump, sprint;
    private float yaw;

    BotViewScreen(BotManager manager, BotClient bot, Screen parent) {
        super(Text.literal("Sterowanie " + bot.nick()));
        this.manager = manager;
        this.bot = bot;
        this.parent = parent;
    }

    private void update() {
        float f = (forward ? 1 : 0) - (back ? 1 : 0);
        float s = (left ? -1 : 0) + (right ? 1 : 0);
        manager.manualInput(bot, f, s, jump, sprint);
    }

    @Override
    public boolean keyPressed(KeyInput key) {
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

    @Override
    public boolean keyReleased(KeyInput key) {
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

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        int l = width / 2 - 180, t = height / 2 - 95;
        ctx.fill(l + 4, t, l + 356, t + 190, 0xEE111923);
        ctx.fill(l, t + 4, l + 360, t + 186, 0xEE111923);
        ctx.fill(l + 10, t + 10, l + 350, t + 12, 0xFFFF895E);
        ctx.drawCenteredTextWithShadow(textRenderer, "STEROWANIE BOTEM · " + bot.nick(), width / 2, t + 22, 0xFFFF895E);
        ctx.drawCenteredTextWithShadow(textRenderer, "WASD — ruch   SPACE — skok   SHIFT — sprint", width / 2, t + 52, 0xFFE4EAF2);
        ctx.drawCenteredTextWithShadow(textRenderer, bot.status() + " · XYZ " +
                String.format("%.1f / %.1f / %.1f", bot.x(), bot.y(), bot.z()), width / 2, t + 88, 0xFF71D6B0);
        ctx.drawCenteredTextWithShadow(textRenderer, "Ręczne sterowanie ruchem; to nie jest obraz 3D świata bota.", width / 2, t + 120, 0xFFFFC56E);
        ctx.drawCenteredTextWithShadow(textRenderer, "ESC — powrót", width / 2, t + 155, 0xFF9BA8B8);
    }

    @Override
    public void close() {
        forward = back = left = right = jump = sprint = false;
        update();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() { return false; }
}
