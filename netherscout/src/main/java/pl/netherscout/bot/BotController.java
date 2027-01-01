package pl.netherscout.bot;

import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.ServerboundClientTickEndPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.player.ServerboundMovePlayerPosRotPacket;
import pl.netherscout.core.PathWalker;
import pl.netherscout.core.Pathfinder;
import pl.netherscout.core.PatrolManager;
import pl.netherscout.core.Physics;

import java.util.List;

/** Ruch bota: patrol po okręgu, omijanie przeszkód, wysyłanie pozycji. */
final class BotController {
    private final BotClient bot;
    final Physics physics = new Physics();
    private final PathWalker walker = new PathWalker();
    private final PatrolManager patrol = new PatrolManager();
    private int replanDelay, failures;

    BotController(BotClient bot) {
        this.bot = bot;
    }

    /** Nowe uruchomienie bota: środek okręgu to miejsce startu. */
    void resetPatrol() {
        patrol.reset();
        failures = 0;
    }

    void teleported(double x, double y, double z) {
        physics.teleport(x, y, z);
        walker.stop();
        replanDelay = 20;
    }

    void tick(WorldModel world) {
        if (!patrol.hasCenter()) {
            patrol.setCenter(physics.x, physics.z, bot.index, bot.settings().radius);
        }
        if (bot.food.busy() || !bot.patrolling) {
            walker.stop();
        } else if (walker.idle() && physics.onGround && --replanDelay <= 0) {
            plan(world);
        }
        walker.tick(world, physics);
        bot.send(new ServerboundMovePlayerPosRotPacket(physics.onGround, physics.collided,
                physics.x, physics.y, physics.z, walker.yaw, 0f));
        bot.send(ServerboundClientTickEndPacket.INSTANCE);
    }

    private void plan(WorldModel world) {
        replanDelay = 10;
        int radius = bot.settings().radius;
        int[] target = patrol.target(radius);
        if (Math.hypot(physics.x - target[0], physics.z - target[1]) <= 4) {
            patrol.advance();
            target = patrol.target(radius);
        }
        int x = (int) Math.floor(physics.x), z = (int) Math.floor(physics.z);
        int y = (int) Math.floor(physics.y + 0.01);
        Pathfinder.Node start = Pathfinder.standable(world, x, y, z);
        // bot stojący na krawędzi może mieć środek poza blokiem podparcia
        for (int dx = -1; start == null && dx <= 1; dx++) {
            for (int dz = -1; start == null && dz <= 1; dz++) {
                start = Pathfinder.standable(world, x + dx, y, z + dz);
            }
        }
        if (start == null) {
            replanDelay = 40;
            return;
        }
        List<Pathfinder.Node> path = Pathfinder.find(world, start, target[0], target[1], bot.settings().preferredY, 6000);
        if (path.size() < 3) {
            patrol.advance();
            replanDelay = 20;
            if (++failures == 8) bot.log("BŁĄD: nie znajduję drogi (lawa, przepaść lub niezaładowany teren).");
            return;
        }
        failures = 0;
        walker.setPath(path);
    }
}
