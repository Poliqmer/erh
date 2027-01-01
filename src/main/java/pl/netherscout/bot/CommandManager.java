package pl.netherscout.bot;

import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.ServerboundChatCommandPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.ServerboundChatPacket;

import java.util.BitSet;

/** Wysyłanie komend i wiadomości. Tylko z wątku botów. */
final class CommandManager {
    private final BotClient bot;

    CommandManager(BotClient bot) {
        this.bot = bot;
    }

    /** "/coś" to komenda, reszta to czat. */
    void submit(String line) {
        String text = line.strip();
        if (text.isEmpty()) return;
        if (!bot.inGame()) {
            bot.log("Bot nie jest w grze, nie wysłano.");
            return;
        }
        if (text.startsWith("/")) {
            command(text.substring(1));
        } else {
            if (text.length() > 256) text = text.substring(0, 256);
            // wiadomość niepodpisana: serwer offline-mode nie wymaga podpisów
            bot.send(new ServerboundChatPacket(text, System.currentTimeMillis(), 0L, null, 0, new BitSet(), 0));
            bot.log("> " + text);
        }
    }

    void command(String command) {
        bot.send(new ServerboundChatCommandPacket(command));
        String shown = command.matches("(?i)(login|register|l|reg) .*") ? command.split(" ")[0] + " ****" : command;
        bot.log("> /" + shown);
    }
}
