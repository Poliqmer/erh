package pl.netherscout.bot;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pl.netherscout.config.ConfigManager;
import pl.netherscout.core.MapManager;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Sześć botów na osobnym wątku (20 ticków/s). Główny wątek gry nie jest blokowany. */
public final class BotManager {
    private static final Logger LOG = LoggerFactory.getLogger("netherscout");

    public final ConfigManager config;
    public final MapManager map = new MapManager();
    private final List<BotClient> bots = new ArrayList<>();
    private final ScheduledExecutorService thread = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "NetherScout-bots");
        t.setDaemon(true);
        return t;
    });
    private final Future<?>[] pending = new Future<?>[ConfigManager.BOTS];
    private int ticks;

    public BotManager(ConfigManager config) {
        this.config = config;
        config.loadPoints(map);
        for (int i = 0; i < ConfigManager.BOTS; i++) bots.add(new BotClient(i, this));
        thread.scheduleAtFixedRate(this::tick, 50, 50, TimeUnit.MILLISECONDS);
    }

    public List<BotClient> bots() { return bots; }

    public ConfigManager.Settings settings() { return config.settings; }

    private void tick() {
        for (BotClient bot : bots) {
            try {
                bot.tick();
            } catch (Throwable e) {
                // wyjątek nie może zatrzymać harmonogramu
                LOG.error("Błąd bota {}", bot.index + 1, e);
                bot.log("BŁĄD wewnętrzny: " + e);
                bot.stop();
            }
        }
        if (++ticks % 600 == 0 && map.takeDirty()) config.savePoints(map);
    }

    public void start(BotClient bot) {
        thread.execute(() -> {
            cancelPending(bot);
            bot.start();
        });
    }

    public void stop(BotClient bot) {
        thread.execute(() -> {
            cancelPending(bot);
            bot.stop();
        });
    }

    private void cancelPending(BotClient bot) {
        if (pending[bot.index] != null) pending[bot.index].cancel(false);
    }

    /** Boty startują co 5 s, żeby serwer nie odrzucił ich za zbyt częste łączenie. */
    public void startAll() {
        thread.execute(() -> {
            for (BotClient bot : bots) {
                cancelPending(bot);
                pending[bot.index] = thread.schedule(bot::start, bot.index * 5L, TimeUnit.SECONDS);
            }
        });
    }

    public void stopAll() {
        thread.execute(() -> bots.forEach(bot -> {
            cancelPending(bot);
            bot.stop();
        }));
    }

    public void submit(BotClient bot, String line) {
        thread.execute(() -> bot.commands.submit(line));
    }

    public void manualInput(BotClient bot, float forward, float strafe, boolean jump, boolean sprint) {
        thread.execute(() -> bot.manualInput(forward, strafe, jump, sprint));
    }

    public void manualLook(BotClient bot, float yaw) {
        thread.execute(() -> bot.manualLook(yaw));
    }

    public void tpaNow(BotClient bot) {
        thread.execute(bot::tpa);
    }

    public void togglePatrol(BotClient bot) {
        bot.patrolling = !bot.patrolling;
    }

    public void setTpaEnabled(boolean enabled) {
        config.settings.tpaEnabled = enabled;
        config.save();
        if (enabled) thread.execute(() -> bots.forEach(BotClient::tpa));
    }

    public void shutdown() {
        stopAll();
        thread.execute(() -> config.savePoints(map));
        config.save();
        thread.shutdown();
        try {
            thread.awaitTermination(3, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
