package pl.netherscout.bot;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import org.geysermc.mcprotocollib.protocol.data.game.entity.player.Hand;
import org.geysermc.mcprotocollib.protocol.data.game.inventory.ContainerActionType;
import org.geysermc.mcprotocollib.protocol.data.game.inventory.MoveToHotbarAction;
import org.geysermc.mcprotocollib.protocol.data.game.item.ItemStack;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.inventory.ServerboundContainerClickPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.player.ServerboundSetCarriedItemPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.player.ServerboundUseItemPacket;

import java.util.Arrays;
import java.util.Collections;
import java.util.Set;

/** Ekwipunek, /kit i jedzenie. Sloty jak w oknie ekwipunku: 9-35 plecak, 36-44 pasek. */
final class FoodManager {
    private static final Set<String> BAD = Set.of("spider_eye", "poisonous_potato", "pufferfish", "chorus_fruit",
            "suspicious_stew", "rotten_flesh");

    private final BotClient bot;
    private final ItemStack[] slots = new ItemStack[46];
    private int stateId, sequence;
    private int eating, wait, kitCooldown, kitCheck;

    FoodManager(BotClient bot) {
        this.bot = bot;
    }

    void reset() {
        Arrays.fill(slots, null);
        eating = wait = kitCooldown = kitCheck = 0;
        stateId = sequence = 0;
    }

    boolean busy() {
        return eating > 0 || wait > 0;
    }

    void contents(int state, ItemStack[] items) {
        stateId = state;
        Arrays.fill(slots, null);
        System.arraycopy(items, 0, slots, 0, Math.min(items.length, slots.length));
    }

    void slot(int state, int slot, ItemStack item) {
        stateId = state;
        if (slot >= 0 && slot < slots.length) slots[slot] = item;
    }

    /** Numeracja ekwipunku gracza: 0-8 pasek, 9-35 plecak. */
    void inventorySlot(int slot, ItemStack item) {
        if (slot >= 0 && slot < 9) slots[36 + slot] = item;
        else if (slot >= 9 && slot < 36) slots[slot] = item;
    }

    private static boolean isFood(ItemStack stack) {
        if (stack == null || stack.getAmount() <= 0) return false;
        Item item = Registries.ITEM.get(stack.getId());
        return item.getComponents().contains(DataComponentTypes.FOOD)
                && !BAD.contains(Registries.ITEM.getId(item).getPath());
    }

    private int find(int from, int to) {
        for (int i = from; i <= to; i++) if (isFood(slots[i])) return i;
        return -1;
    }

    void requestKit() {
        String kit = bot.settings().kitCommand;
        if (kit.isBlank()) return;
        bot.commands.command(kit);
        kitCooldown = 20 * 60;
        kitCheck = 100;
    }

    void tick(float yaw) {
        if (kitCooldown > 0) kitCooldown--;
        if (kitCheck > 0 && --kitCheck == 0 && find(9, 44) < 0) {
            bot.log("BŁĄD: po /" + bot.settings().kitCommand + " nie ma jedzenia w ekwipunku (brak uprawnień, cooldown lub kit bez jedzenia).");
        }
        if (wait > 0) {
            wait--;
            return;
        }
        if (eating > 0) {
            eating--;
            return;
        }
        if (!bot.settings().autoEat || bot.food() > bot.settings().hungerThreshold) return;

        int hotbar = find(36, 44);
        if (hotbar >= 0) {
            bot.send(new ServerboundSetCarriedItemPacket(hotbar - 36));
            bot.send(new ServerboundUseItemPacket(Hand.MAIN_HAND, ++sequence, yaw, 0f));
            eating = 40;
            bot.log("Jem (głód " + bot.food() + "/20)");
            return;
        }
        int backpack = find(9, 35);
        if (backpack >= 0) {
            bot.send(new ServerboundContainerClickPacket(0, stateId, backpack, ContainerActionType.MOVE_TO_HOTBAR_SLOT,
                    MoveToHotbarAction.SLOT_9, null, Collections.emptyMap()));
            wait = 20;
            return;
        }
        if (kitCooldown == 0) requestKit();
    }
}
