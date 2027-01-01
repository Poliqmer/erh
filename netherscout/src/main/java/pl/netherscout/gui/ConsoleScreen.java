package pl.netherscout.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import pl.netherscout.bot.BotClient;
import pl.netherscout.bot.BotManager;

import java.util.ArrayList;
import java.util.List;

/** Konsola jednego bota. */
final class ConsoleScreen extends Screen {
    private final BotManager manager;
    private final BotClient bot;
    private final Screen parent;
    private TextFieldWidget input;
    private int scroll;

    ConsoleScreen(BotManager manager, BotClient bot, Screen parent) {
        super(Text.literal("Konsola " + bot.nick()));
        this.manager = manager;
        this.bot = bot;
        this.parent = parent;
    }

    @Override
    protected void init() {
        input = new TextFieldWidget(textRenderer, 8, height - 26, width - 80, 18, Text.empty());
        input.setMaxLength(256);
        addDrawableChild(input);
        setInitialFocus(input);
        addDrawableChild(ButtonWidget.builder(Text.literal("Wyślij"), b -> send())
                .dimensions(width - 68, height - 27, 60, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Wróć"), b -> close())
                .dimensions(width - 68, 6, 60, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("TPA teraz"), b -> manager.tpaNow(bot))
                .dimensions(width - 142, 6, 70, 20).build());
        addDrawableChild(ButtonWidget.builder(patrolLabel(), b -> {
            manager.togglePatrol(bot);
            b.setMessage(patrolLabel());
        }).dimensions(width - 236, 6, 90, 20).build());
    }

    private Text patrolLabel() {
        return Text.literal(bot.patrolling() ? "Patrol: WŁ" : "Patrol: WYŁ");
    }

    private void send() {
        manager.submit(bot, input.getText());
        input.setText("");
        scroll = 0;
    }

    @Override
    public boolean keyPressed(KeyInput key) {
        if (key.isEnter()) {
            send();
            return true;
        }
        return super.keyPressed(key);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll = Math.max(0, scroll + (int) Math.signum(vertical) * 3);
        return true;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawTextWithShadow(textRenderer, bot.nick() + "  " + bot.status(), 8, 12, MapScreen.color(bot.index));
        ctx.fill(6, 30, width - 6, height - 32, 0xB0000000);

        List<OrderedText> lines = new ArrayList<>();
        for (String entry : bot.console()) lines.addAll(textRenderer.wrapLines(Text.literal(entry), width - 20));
        int visible = Math.max(1, (height - 66) / 10);
        scroll = Math.min(scroll, Math.max(0, lines.size() - visible));
        int from = Math.max(0, lines.size() - visible - scroll);
        int y = 34;
        for (int i = from; i < Math.min(lines.size(), from + visible); i++, y += 10) {
            ctx.drawTextWithShadow(textRenderer, lines.get(i), 10, y, 0xFFFFFFFF);
        }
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
