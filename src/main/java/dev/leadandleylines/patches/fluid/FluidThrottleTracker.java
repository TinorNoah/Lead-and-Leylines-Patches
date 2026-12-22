package dev.leadandleylines.patches.fluid;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

public final class FluidThrottleTracker {
    public static final int HORIZONTAL_CHUNK_RADIUS = 2;
    public static final int VERTICAL_BLOCK_RANGE = 16;
    public static final int VERTICAL_REBUILD_THRESHOLD = 4;
    public static final float DELAY_CHANCE = 0.50F;

    private static final Object2ObjectMap<ResourceKey<Level>, Long2ObjectMap<YRange>> ACTIVE_CHUNKS =
        new Object2ObjectOpenHashMap<>();
    private static final Object2ObjectMap<ResourceKey<Level>, Map<UUID, PlayerAnchor>> PLAYER_ANCHORS =
        new Object2ObjectOpenHashMap<>();
    private static final Set<ResourceKey<Level>> DIRTY_DIMS = new HashSet<>();

    private FluidThrottleTracker() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(FluidThrottleTracker::onPlayerLogin);
        NeoForge.EVENT_BUS.addListener(FluidThrottleTracker::onPlayerLogout);
        NeoForge.EVENT_BUS.addListener(FluidThrottleTracker::onDimensionChange);
        NeoForge.EVENT_BUS.addListener(FluidThrottleTracker::onLevelTickPre);
        NeoForge.EVENT_BUS.addListener(FluidThrottleTracker::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(FluidThrottleTracker::onServerStopping);
    }

    private static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        DIRTY_DIMS.add(event.getEntity().level().dimension());
    }

    private static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        DIRTY_DIMS.add(event.getEntity().level().dimension());
    }

    private static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        DIRTY_DIMS.add(event.getFrom());
        DIRTY_DIMS.add(event.getTo());
    }

    private static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            ResourceKey<Level> dim = level.dimension();
            ACTIVE_CHUNKS.remove(dim);
            PLAYER_ANCHORS.remove(dim);
            DIRTY_DIMS.remove(dim);
        }
    }

    private static void onServerStopping(ServerStoppingEvent event) {
        ACTIVE_CHUNKS.clear();
        PLAYER_ANCHORS.clear();
        DIRTY_DIMS.clear();
    }

    private static void onLevelTickPre(LevelTickEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        ResourceKey<Level> dim = level.dimension();
        List<? extends Player> players = level.players();
        Map<UUID, PlayerAnchor> previous = PLAYER_ANCHORS.get(dim);
        boolean dirty = DIRTY_DIMS.remove(dim) || hasChanged(previous, players);
        if (!dirty) {
            return;
        }

        Map<UUID, PlayerAnchor> currentAnchors = new HashMap<>(players.size());
        Long2ObjectMap<YRange> chunkMap = ACTIVE_CHUNKS.computeIfAbsent(dim, k -> new Long2ObjectOpenHashMap<>());
        chunkMap.clear();
        for (Player player : players) {
            BlockPos bp = player.blockPosition();
            int chunkX = bp.getX() >> 4;
            int chunkZ = bp.getZ() >> 4;
            int y = bp.getY();
            currentAnchors.put(player.getUUID(), new PlayerAnchor(chunkX, chunkZ, y));
            addPlayerChunks(chunkMap, chunkX, chunkZ, y, HORIZONTAL_CHUNK_RADIUS, VERTICAL_BLOCK_RANGE);
        }
        if (currentAnchors.isEmpty()) {
            PLAYER_ANCHORS.remove(dim);
        } else {
            PLAYER_ANCHORS.put(dim, currentAnchors);
        }
    }

    public static boolean canDelay(ServerLevel level, BlockPos pos) {
        long chunkKey = ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);
        if (level.getForcedChunks().contains(chunkKey)) {
            return false;
        }
        if (FtbChunksClaimGuard.isClaimed(level, pos)) {
            return false;
        }
        Long2ObjectMap<YRange> chunkMap = ACTIVE_CHUNKS.get(level.dimension());
        if (chunkMap == null) {
            return true;
        }
        YRange range = chunkMap.get(chunkKey);
        return range == null || !range.contains(pos.getY());
    }

    private static boolean hasChanged(Map<UUID, PlayerAnchor> previous, List<? extends Player> players) {
        if (previous == null) {
            return !players.isEmpty();
        }
        if (previous.size() != players.size()) {
            return true;
        }
        for (Player player : players) {
            PlayerAnchor prev = previous.get(player.getUUID());
            BlockPos bp = player.blockPosition();
            if (prev == null || prev.needsRebuild(bp.getX() >> 4, bp.getZ() >> 4, bp.getY())) {
                return true;
            }
        }
        return false;
    }

    static void addPlayerChunks(
        Map<Long, YRange> target,
        int chunkX,
        int chunkZ,
        int y,
        int horizontalRadius,
        int verticalRange
    ) {
        int minY = y - verticalRange;
        int maxY = y + verticalRange;
        for (int dx = -horizontalRadius; dx <= horizontalRadius; dx++) {
            for (int dz = -horizontalRadius; dz <= horizontalRadius; dz++) {
                long key = packChunk(chunkX + dx, chunkZ + dz);
                YRange existing = target.get(key);
                if (existing == null) {
                    target.put(key, new YRange(minY, maxY));
                } else {
                    existing.merge(minY, maxY);
                }
            }
        }
    }

    static long packChunk(int chunkX, int chunkZ) {
        return ((long) chunkX & 0xFFFFFFFFL) | (((long) chunkZ & 0xFFFFFFFFL) << 32);
    }

    static final class PlayerAnchor {
        final int chunkX;
        final int chunkZ;
        final int y;

        PlayerAnchor(int chunkX, int chunkZ, int y) {
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
            this.y = y;
        }

        boolean needsRebuild(int newChunkX, int newChunkZ, int newY) {
            return this.chunkX != newChunkX
                || this.chunkZ != newChunkZ
                || Math.abs(this.y - newY) >= VERTICAL_REBUILD_THRESHOLD;
        }
    }

    static final class YRange {
        int min;
        int max;

        YRange(int min, int max) {
            this.min = min;
            this.max = max;
        }

        void merge(int otherMin, int otherMax) {
            if (otherMin < this.min) this.min = otherMin;
            if (otherMax > this.max) this.max = otherMax;
        }

        boolean contains(int y) {
            return y >= this.min && y <= this.max;
        }
    }

    public static void main(String[] args) {
        PlayerAnchor anchor = new PlayerAnchor(10, -5, 64);
        assert !anchor.needsRebuild(10, -5, 67);
        assert anchor.needsRebuild(10, -5, 68);
        assert anchor.needsRebuild(11, -5, 64);
        assert anchor.needsRebuild(10, -4, 64);

        Map<Long, YRange> chunks = new HashMap<>();
        addPlayerChunks(chunks, 0, 0, 64, 2, 16);
        assert chunks.size() == 25;
        assert chunks.get(packChunk(2, -2)).contains(48);
        assert chunks.get(packChunk(2, -2)).contains(80);
        assert !chunks.get(packChunk(2, -2)).contains(81);
        assert !chunks.containsKey(packChunk(3, 0));

        // Overlapping player at higher Y merges range instead of overwriting
        addPlayerChunks(chunks, 0, 0, 120, 2, 16);
        YRange merged = chunks.get(packChunk(0, 0));
        assert merged.contains(48);
        assert merged.contains(136);
        assert !merged.contains(47);
        assert !merged.contains(137);
        System.out.println("FluidThrottleTracker self-check passed");
    }
}
