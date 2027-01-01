package pl.netherscout.bot;

import org.geysermc.mcprotocollib.network.event.session.DisconnectedEvent;
import org.geysermc.mcprotocollib.network.packet.Packet;
import org.geysermc.mcprotocollib.protocol.data.game.ClientCommand;
import org.geysermc.mcprotocollib.protocol.data.game.ResourcePackStatus;
import org.geysermc.mcprotocollib.protocol.data.game.entity.player.PositionElement;
import org.geysermc.mcprotocollib.protocol.data.game.level.block.BlockChangeEntry;
import org.geysermc.mcprotocollib.protocol.packet.common.clientbound.ClientboundPingPacket;
import org.geysermc.mcprotocollib.protocol.packet.common.clientbound.ClientboundResourcePackPushPacket;
import org.geysermc.mcprotocollib.protocol.packet.common.serverbound.ServerboundPongPacket;
import org.geysermc.mcprotocollib.protocol.packet.common.serverbound.ServerboundResourcePackPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.*;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.player.*;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.inventory.*;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.level.*;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.ServerboundClientCommandPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.ServerboundPlayerLoadedPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.level.ServerboundAcceptTeleportationPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.level.ServerboundChunkBatchReceivedPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.player.ServerboundMovePlayerPosRotPacket;
import pl.netherscout.config.ConfigManager;
import pl.netherscout.core.MapManager;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** Jeden niezależny bot: stan, konsola i obsługa protokołu. Logika działa w wątku botów. */
public final class BotClient {
    public enum Status { OFFLINE, CONNECTING, ONLINE, DEAD }

    private static final int MAX_RECONNECTS = 5;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    public final int index;
    private final BotManager manager;
    private final ArrayDeque<String> console = new ArrayDeque<>();
    private final WorldModel world = new WorldModel();
    final CommandManager commands = new CommandManager(this);
    final FoodManager food = new FoodManager(this);
    private final BotController controller = new BotController(this);

    private BotConnection connection;
    private boolean wanted, spawned, firstJoin;
    private int reconnects, reconnectIn, connectTicks, joinTicks, respawnIn;

    private volatile Status status = Status.OFFLINE;
    private volatile float health;
    private volatile int hunger = 20;
    private volatile double x, y, z;
    private volatile String dimension = "-";
    volatile boolean patrolling = true;

    BotClient(int index, BotManager manager) {
        this.index = index;
        this.manager = manager;
    }

    // --- dane dla GUI ---
    public String nick() { return manager.settings().nicks[index]; }
    public Status status() { return status; }
    public float health() { return health; }
    public int food() { return hunger; }
    public double x() { return x; }
    public double y() { return y; }
    public double z() { return z; }
    public String dimension() { return dimension; }
    public boolean patrolling() { return patrolling; }

    public void manualInput(float forward, float strafe, boolean jump, boolean sprint) {
        controller.setManualInput(forward, strafe, jump, sprint);
    }

    public void manualLook(float yaw) { controller.setManualYaw(yaw); }

    public List<String> console() {
        synchronized (console) {
            return new ArrayList<>(console);
        }
    }

    void log(String message) {
        synchronized (console) {
            console.addLast("[" + LocalTime.now().format(TIME) + "] " + message);
            while (console.size() > 500) console.removeFirst();
        }
    }

    ConfigManager.Settings settings() { return manager.settings(); }

    boolean inGame() { return connection != null && spawned; }

    void send(Packet packet) {
        if (connection != null) connection.send(packet);
    }

    // --- sterowanie (wątek botów) ---
    void start() {
        if (wanted) return;
        wanted = true;
        reconnects = 0;
        reconnectIn = 0;
        controller.resetPatrol();
        connect();
    }

    void stop() {
        wanted = false;
        close();
        log("Zatrzymany.");
    }

    private void close() {
        if (connection != null) {
            connection.close();
            connection = null;
        }
        spawned = false;
        status = Status.OFFLINE;
    }

    private void connect() {
        String address = settings().server.strip();
        if (address.isEmpty()) {
            log("BŁĄD: nie podano adresu serwera.");
            wanted = false;
            return;
        }
        String host = address;
        int port = 25565;
        int colon = address.lastIndexOf(':');
        if (colon > 0 && address.indexOf(':') == colon) {
            host = address.substring(0, colon);
            try {
                port = Integer.parseInt(address.substring(colon + 1));
            } catch (NumberFormatException e) {
                port = -1;
            }
        }
        if (port < 1 || port > 65535) {
            log("BŁĄD: zły port w adresie " + address);
            wanted = false;
            return;
        }
        spawned = false;
        health = 0;
        hunger = 20;
        dimension = "-";
        connectTicks = 0;
        firstJoin = true;
        food.reset();
        status = Status.CONNECTING;
        log("Łączę z " + host + ":" + port + " jako " + nick());
        connection = new BotConnection(host, port, nick());
    }

    void tick() {
        if (connection == null) {
            if (wanted && reconnectIn > 0 && --reconnectIn == 0) connect();
            return;
        }
        Object event;
        while (connection != null && (event = connection.poll()) != null) {
            if (event instanceof DisconnectedEvent d) {
                disconnected(d);
            } else {
                try {
                    handle((Packet) event);
                } catch (RuntimeException e) {
                    log("BŁĄD protokołu: " + e);
                }
            }
        }
        if (connection == null) return;
        if (!spawned) {
            if (++connectTicks > 20 * 30) {
                log("BŁĄD: serwer nie wpuścił bota w 30 s.");
                close();
                scheduleReconnect();
            }
            return;
        }
        if (status == Status.DEAD) {
            if (--respawnIn <= 0) {
                send(new ServerboundClientCommandPacket(ClientCommand.RESPAWN));
                respawnIn = 100;
            }
            return;
        }

        joinTicks++;
        if (joinTicks == 40 && firstJoin && !settings().joinCommand.isBlank()) commands.command(settings().joinCommand);
        if (joinTicks == 100) {
            reconnects = 0;
            if (settings().autoEat) food.requestKit();
        }
        if (joinTicks == 160 && firstJoin) {
            firstJoin = false;
            if (settings().tpaEnabled) tpa();
        }
        if (joinTicks < 60) return; // czas na chunki i logowanie
        food.tick(0f);
        controller.tick(world);
        x = controller.physics.x;
        y = controller.physics.y;
        z = controller.physics.z;
    }

    void tpa() {
        if (inGame() && !settings().tpaTarget.isBlank()) commands.command("tpa " + settings().tpaTarget);
    }

    private void disconnected(DisconnectedEvent event) {
        String reason = ChatFormat.plain(event.getReason());
        log("Rozłączono: " + reason + (event.getCause() != null ? " (" + event.getCause() + ")" : ""));
        connection = null;
        spawned = false;
        status = Status.OFFLINE;
        scheduleReconnect();
    }

    private void scheduleReconnect() {
        if (!wanted) return;
        if (++reconnects > MAX_RECONNECTS) {
            log("BŁĄD: " + MAX_RECONNECTS + " nieudanych prób, przestaję łączyć.");
            wanted = false;
            return;
        }
        int seconds = reconnects * 10;
        reconnectIn = seconds * 20;
        log("Ponowne łączenie za " + seconds + " s (próba " + reconnects + ")");
    }

    private void enterWorld(String worldName) {
        dimension = worldName.replace("minecraft:", "");
        world.reset(worldName);
    }

    private void found(List<WorldModel.Found> list) {
        for (WorldModel.Found f : list) {
            manager.map.add(new MapManager.Point(settings().server, dimension, f.type(), f.x(), f.y(), f.z(),
                    index, nick(), System.currentTimeMillis()));
        }
    }

    private void handle(Packet packet) {
        if (packet instanceof ClientboundLoginPacket p) {
            enterWorld(p.getCommonPlayerSpawnInfo().getWorldName().asString());
        } else if (packet instanceof ClientboundRespawnPacket p) {
            enterWorld(p.getCommonPlayerSpawnInfo().getWorldName().asString());
            spawned = false;
            connectTicks = 0;
        } else if (packet instanceof ClientboundPlayerPositionPacket p) {
            position(p);
        } else if (packet instanceof ClientboundSetHealthPacket p) {
            health = p.getHealth();
            hunger = p.getFood();
            if (health <= 0 && status != Status.DEAD) {
                status = Status.DEAD;
                respawnIn = 100;
                log("Bot zginął. Odrodzenie za 5 s.");
            } else if (health > 0 && status == Status.DEAD) {
                status = Status.ONLINE;
                controller.resetPatrol();
            }
        } else if (packet instanceof ClientboundPlayerCombatKillPacket p) {
            log(ChatFormat.plain(p.getMessage()));
        } else if (packet instanceof ClientboundSystemChatPacket p) {
            if (!p.isOverlay()) log(ChatFormat.plain(p.getContent()));
        } else if (packet instanceof ClientboundPlayerChatPacket p) {
            String text = p.getUnsignedContent() != null ? ChatFormat.plain(p.getUnsignedContent()) : p.getContent();
            log("<" + ChatFormat.plain(p.getName()) + "> " + text);
        } else if (packet instanceof ClientboundDisguisedChatPacket p) {
            log("<" + ChatFormat.plain(p.getName()) + "> " + ChatFormat.plain(p.getMessage()));
        } else if (packet instanceof ClientboundLevelChunkWithLightPacket p) {
            found(world.load(p.getX(), p.getZ(), p.getChunkData()));
        } else if (packet instanceof ClientboundForgetLevelChunkPacket p) {
            world.forget(p.getX(), p.getZ());
        } else if (packet instanceof ClientboundChunkBatchFinishedPacket) {
            send(new ServerboundChunkBatchReceivedPacket(5f));
        } else if (packet instanceof ClientboundBlockUpdatePacket p) {
            block(p.getEntry());
        } else if (packet instanceof ClientboundSectionBlocksUpdatePacket p) {
            for (BlockChangeEntry e : p.getEntries()) block(e);
        } else if (packet instanceof ClientboundContainerSetContentPacket p) {
            if (p.getContainerId() == 0) food.contents(p.getStateId(), p.getItems());
        } else if (packet instanceof ClientboundContainerSetSlotPacket p) {
            if (p.getContainerId() == 0) food.slot(p.getStateId(), p.getSlot(), p.getItem());
        } else if (packet instanceof ClientboundSetPlayerInventoryPacket p) {
            food.inventorySlot(p.getSlot(), p.getContents());
        } else if (packet instanceof ClientboundPingPacket p) {
            send(new ServerboundPongPacket(p.getId()));
        } else if (packet instanceof ClientboundResourcePackPushPacket p) {
            // bot nie renderuje, więc tylko potwierdza paczkę
            send(new ServerboundResourcePackPacket(p.getId(), ResourcePackStatus.ACCEPTED));
            send(new ServerboundResourcePackPacket(p.getId(), ResourcePackStatus.SUCCESSFULLY_LOADED));
        }
    }

    private void block(BlockChangeEntry e) {
        world.set(e.getPosition().getX(), e.getPosition().getY(), e.getPosition().getZ(), e.getBlock());
    }

    private void position(ClientboundPlayerPositionPacket p) {
        List<PositionElement> rel = p.getRelatives();
        double nx = p.getPosition().getX() + (rel.contains(PositionElement.X) ? controller.physics.x : 0);
        double ny = p.getPosition().getY() + (rel.contains(PositionElement.Y) ? controller.physics.y : 0);
        double nz = p.getPosition().getZ() + (rel.contains(PositionElement.Z) ? controller.physics.z : 0);
        controller.teleported(nx, ny, nz);
        x = nx;
        y = ny;
        z = nz;
        send(new ServerboundAcceptTeleportationPacket(p.getId()));
        send(new ServerboundMovePlayerPosRotPacket(false, false, nx, ny, nz, p.getYRot(), p.getXRot()));
        if (!spawned) {
            spawned = true;
            joinTicks = 0;
            if (status != Status.DEAD) status = Status.ONLINE;
            send(ServerboundPlayerLoadedPacket.INSTANCE);
            log("W grze: " + dimension);
        }
    }
}
