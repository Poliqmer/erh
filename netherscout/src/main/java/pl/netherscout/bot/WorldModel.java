package pl.netherscout.bot;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.block.Block;
import org.geysermc.mcprotocollib.protocol.codec.MinecraftTypes;
import org.geysermc.mcprotocollib.protocol.data.game.chunk.ChunkSection;
import pl.netherscout.core.BlockGrid;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Świat widziany przez jednego bota. Używany tylko z wątku botów. */
final class WorldModel implements BlockGrid {
    record Found(String type, int x, int y, int z) {}

    private final Map<Long, ChunkSection[]> chunks = new HashMap<>();
    private int minY = 0;

    void reset(String dimension) {
        chunks.clear();
        minY = dimension.endsWith("overworld") ? -64 : 0;
    }

    private static long key(int cx, int cz) {
        return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
    }

    void forget(int cx, int cz) {
        chunks.remove(key(cx, cz));
    }

    /** Zapisuje chunk i zwraca interesujące bloki, które w nim są. */
    List<Found> load(int cx, int cz, byte[] data) {
        ByteBuf buf = Unpooled.wrappedBuffer(data);
        List<ChunkSection> sections = new ArrayList<>();
        try {
            while (buf.isReadable()) {
                sections.add(MinecraftTypes.readChunkSection(buf, Block.STATE_IDS.size(), 64));
            }
        } finally {
            buf.release();
        }
        chunks.put(key(cx, cz), sections.toArray(new ChunkSection[0]));

        List<Found> found = new ArrayList<>();
        for (int s = 0; s < sections.size(); s++) {
            ChunkSection section = sections.get(s);
            if (section.isBlockCountEmpty()) continue;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        String type = BlockInfo.of(section.getBlock(x, y, z)).interesting();
                        if (type != null) found.add(new Found(type, cx * 16 + x, minY + s * 16 + y, cz * 16 + z));
                    }
                }
            }
        }
        return found;
    }

    void set(int x, int y, int z, int state) {
        ChunkSection[] sections = chunks.get(key(x >> 4, z >> 4));
        int s = (y - minY) >> 4;
        if (sections == null || s < 0 || s >= sections.length) return;
        sections[s].setBlock(x & 15, (y - minY) & 15, z & 15, state);
    }

    private BlockInfo.Info info(int x, int y, int z) {
        ChunkSection[] sections = chunks.get(key(x >> 4, z >> 4));
        if (sections == null) return null;
        int s = (y - minY) >> 4;
        if (s < 0 || s >= sections.length) return BlockInfo.of(0);
        return BlockInfo.of(sections[s].getBlock(x & 15, (y - minY) & 15, z & 15));
    }

    @Override
    public double height(int x, int y, int z) {
        BlockInfo.Info i = info(x, y, z);
        return i == null ? -1 : i.height();
    }

    @Override
    public boolean danger(int x, int y, int z) {
        BlockInfo.Info i = info(x, y, z);
        return i != null && i.danger();
    }
}
