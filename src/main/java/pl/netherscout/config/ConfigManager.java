package pl.netherscout.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pl.netherscout.core.MapManager;
import pl.netherscout.core.Nicks;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

public final class ConfigManager {
    public static final int BOTS = 6;
    private static final Logger LOG = LoggerFactory.getLogger("netherscout");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final class Settings {
        public volatile String server = "";
        public String[] nicks = new String[BOTS];
        public volatile int radius = 200;
        /** Preferowana wysokość chodzenia, 0 = dowolna. */
        public volatile int preferredY = 0;
        public volatile boolean autoWalk = true;
        public volatile boolean autoEat = true;
        public volatile int hungerThreshold = 14;
        public volatile String kitCommand = "kit gracz";
        public volatile boolean tpaEnabled = false;
        public volatile String tpaTarget = "_poliqmer";
        /** Np. "login haslo" dla serwerów z logowaniem. Zapisywane jawnym tekstem. */
        public volatile String joinCommand = "";
    }

    private final Path dir = FabricLoader.getInstance().getConfigDir().resolve("netherscout");
    public final Settings settings;

    public ConfigManager() {
        Settings loaded = read(dir.resolve("config.json"), new TypeToken<Settings>() {});
        settings = loaded != null ? loaded : new Settings();
        if (settings.nicks == null || settings.nicks.length != BOTS) settings.nicks = new String[BOTS];
        for (int i = 0; i < BOTS; i++) {
            if (!Nicks.valid(settings.nicks[i])) settings.nicks[i] = Nicks.random();
        }
        save();
    }

    public void loadPoints(MapManager map) {
        map.load(read(dir.resolve("points.json"), new TypeToken<List<MapManager.Point>>() {}));
    }

    public synchronized void savePoints(MapManager map) {
        write(dir.resolve("points.json"), GSON.toJson(map.all()));
    }

    public synchronized void save() {
        write(dir.resolve("config.json"), GSON.toJson(settings));
    }

    private static <T> T read(Path file, TypeToken<T> type) {
        if (!Files.exists(file)) return null;
        try {
            return GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), type.getType());
        } catch (IOException | RuntimeException e) {
            LOG.warn("Nie można odczytać {}: {}", file, e.toString());
            return null;
        }
    }

    private static void write(Path file, String json) {
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, json, StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOG.warn("Nie można zapisać {}: {}", file, e.toString());
        }
    }
}