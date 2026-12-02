package cn.yhnsoft.sniffercraft.sniffer;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Client-side copy of placed egg traits, synchronized by {@link SnifferEggNetwork}. */
public final class SnifferEggClientCache {
    private static final Map<ResourceKey<Level>, Map<BlockPos, SnifferStats>> EGGS = new HashMap<>();

    private SnifferEggClientCache() {}

    public static SnifferStats get(ResourceKey<Level> dimension, BlockPos pos) {
        return EGGS.getOrDefault(dimension, Map.of()).get(pos);
    }

    static void clear(ResourceKey<Level> dimension) {
        EGGS.remove(dimension);
    }

    static void put(ResourceKey<Level> dimension, BlockPos pos, SnifferStats stats) {
        EGGS.computeIfAbsent(dimension, ignored -> new HashMap<>()).put(pos.immutable(), stats);
    }

    static void remove(ResourceKey<Level> dimension, BlockPos pos) {
        Map<BlockPos, SnifferStats> eggs = EGGS.get(dimension);
        if (eggs != null) {
            eggs.remove(pos);
        }
    }
}
