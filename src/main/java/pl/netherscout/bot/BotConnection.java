package pl.netherscout.bot;

import org.geysermc.mcprotocollib.network.ClientSession;
import org.geysermc.mcprotocollib.network.Session;
import org.geysermc.mcprotocollib.network.event.session.DisconnectedEvent;
import org.geysermc.mcprotocollib.network.event.session.SessionAdapter;
import org.geysermc.mcprotocollib.network.factory.ClientNetworkSessionFactory;
import org.geysermc.mcprotocollib.network.packet.Packet;
import org.geysermc.mcprotocollib.protocol.MinecraftProtocol;

import java.net.InetSocketAddress;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/** Jedno połączenie TCP. Zdarzenia sieciowe trafiają do kolejki czytanej przez wątek botów. */
final class BotConnection {
    private final Queue<Object> events = new ConcurrentLinkedQueue<>();
    private final ClientSession session;

    BotConnection(String host, int port, String nick) {
        session = ClientNetworkSessionFactory.factory()
                .setRemoteSocketAddress(InetSocketAddress.createUnresolved(host, port))
                .setProtocol(new MinecraftProtocol(nick))
                .create();
        session.addListener(new SessionAdapter() {
            @Override
            public void packetReceived(Session s, Packet packet) {
                events.add(packet);
            }

            @Override
            public void disconnected(DisconnectedEvent event) {
                events.add(event);
            }
        });
        session.connect(false);
    }

    /** Pakiet albo DisconnectedEvent; null gdy nic nie czeka. */
    Object poll() {
        return events.poll();
    }

    void send(Packet packet) {
        if (session.isConnected()) session.send(packet);
    }

    void close() {
        session.disconnect("Zatrzymano");
    }
}
