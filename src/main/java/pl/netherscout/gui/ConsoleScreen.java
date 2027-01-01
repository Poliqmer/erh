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

final class ConsoleScreen extends Screen {
    private final BotManager manager;
    private final BotClient bot;
    private final Screen parent;
    private TextFieldWidget input;
    private int scroll;

    ConsoleScreen(BotManager manager, BotClient bot, Screen parent) {
        super(Text.literal("Konsola " + bot.nick()));
        this.manager = manager; this.bot = bot; this.parent = parent;
    }

    @Override protected void init() {
        input = new TextFieldWidget(textRenderer, 18, height - 48, width - 150, 22, Text.empty());
        input.setMaxLength(256); addDrawableChild(input); setInitialFocus(input);
        addDrawableChild(ButtonWidget.builder(Text.literal("WYŚLIJ"), b -> send())
                .dimensions(width - 120, height - 49, 100, 24).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("WRÓĆ"), b -> close())
                .dimensions(width - 112, 14, 92, 23).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("TPA"), b -> manager.tpaNow(bot))
                .dimensions(width - 220, 14, 92, 23).build());
    }

    private void send() {
        if (!input.getText().isBlank()) manager.submit(bot, input.getText());
        input.setText(""); scroll = 0;
    }

    @Override public boolean keyPressed(KeyInput key) {
        if (key.isEnter()) { send(); return true; }
        return super.keyPressed(key);
    }

    @Override public boolean mouseScrolled(double x, double y, double h, double v) {
        scroll = Math.max(0, scroll + (int)Math.signum(v) * 3); return true;
    }

    @Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xCC050B13);
        ctx.fill(10, 8, width - 10, height - 34, 0xF0111B28);
        ctx.fill(18, 12, width - 18, 15, MapScreen.color(bot.index));
        ctx.drawTextWithShadow(textRenderer, "BOT CONSOLE  /  " + bot.nick(), 20, 23, 0xFFFF956F);
        ctx.drawTextWithShadow(textRenderer, "STATUS: " + bot.status(), 20, 39, 0xFF9FB2C8);
        ctx.fill(18, 61, width - 18, height - 60, 0xFF0A111B);
        List<OrderedText> lines = new ArrayList<>();
        for (String entry : bot.console()) lines.addAll(textRenderer.wrapLines(Text.literal(entry), width - 52));
        int visible = Math.max(1, (height - 135) / 11);
        scroll = Math.min(scroll, Math.max(0, lines.size() - visible));
        int from = Math.max(0, lines.size() - visible - scroll);
        int y = 70;
        for (int i = from; i < Math.min(lines.size(), from + visible); i++, y += 11)
            ctx.drawTextWithShadow(textRenderer, lines.get(i), 26, y, 0xFFE2EAF3);
        ctx.drawTextWithShadow(textRenderer, "Wpisz komendę bota i naciśnij ENTER", 20, height - 63, 0xFF9FB2C8);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override public void close() { client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
}