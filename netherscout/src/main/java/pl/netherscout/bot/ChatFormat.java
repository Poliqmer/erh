package pl.netherscout.bot;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.TranslationArgument;
import net.minecraft.text.Text;

/** Zamienia komponenty czatu na zwykły tekst. */
final class ChatFormat {
    private ChatFormat() {}

    static String plain(Component component) {
        if (component == null) return "";
        StringBuilder out = new StringBuilder();
        append(component, out, 0);
        return out.toString().replaceAll("§.", "");
    }

    private static void append(Component c, StringBuilder out, int depth) {
        if (depth > 16 || out.length() > 2000) return;
        if (c instanceof TextComponent text) {
            out.append(text.content());
        } else if (c instanceof TranslatableComponent tr) {
            Object[] args = tr.arguments().stream()
                    .map(TranslationArgument::asComponent)
                    .map(ChatFormat::plain)
                    .toArray();
            out.append(Text.translatable(tr.key(), args).getString());
        }
        for (Component child : c.children()) append(child, out, depth + 1);
    }
}
