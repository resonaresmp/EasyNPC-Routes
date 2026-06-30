package org.resonaresmp.easynpcroutes.chunk;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.common.world.ForgeChunkManager;
import org.resonaresmp.easynpcroutes.EasyNpcRoutes;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

// Keeps a square of chunks force-loaded around each walking NPC, following it as it moves: new
// chunks loaded, ones left behind released.
public final class NpcChunkLoader {

    // Half-size of the loaded square, in chunks (2 => 5x5).
    public static final int RADIUS = 2;

    private static final NpcChunkLoader INSTANCE = new NpcChunkLoader();

    private final Map<UUID, Set<Long>> forced = new HashMap<>();

    private NpcChunkLoader() {
    }

    public static NpcChunkLoader get() {
        return INSTANCE;
    }

    // Force-loads the RADIUS square around center for this NPC and drops what's no longer in range.
    public void update(ServerLevel level, UUID npc, ChunkPos center) {
        Set<Long> desired = new HashSet<>();
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                desired.add(ChunkPos.asLong(center.x + dx, center.z + dz));
            }
        }
        Set<Long> current = forced.computeIfAbsent(npc, k -> new HashSet<>());

        // Add newly-needed chunks.
        for (long pos : desired) {
            if (current.add(pos)) {
                ChunkPos cp = new ChunkPos(pos);
                ForgeChunkManager.forceChunk(level, EasyNpcRoutes.MODID, npc, cp.x, cp.z, true, true);
            }
        }
        // Release chunks the NPC has moved away from.
        current.removeIf(pos -> {
            if (desired.contains(pos)) {
                return false;
            }
            ChunkPos cp = new ChunkPos(pos);
            ForgeChunkManager.forceChunk(level, EasyNpcRoutes.MODID, npc, cp.x, cp.z, false, true);
            return true;
        });
    }

    // Releases every chunk forced for this NPC.
    public void release(ServerLevel level, UUID npc) {
        Set<Long> current = forced.remove(npc);
        if (current == null) {
            return;
        }
        for (long pos : current) {
            ChunkPos cp = new ChunkPos(pos);
            ForgeChunkManager.forceChunk(level, EasyNpcRoutes.MODID, npc, cp.x, cp.z, false, true);
        }
    }

    public void releaseAll(ServerLevel level) {
        for (UUID npc : Set.copyOf(forced.keySet())) {
            release(level, npc);
        }
    }
}
