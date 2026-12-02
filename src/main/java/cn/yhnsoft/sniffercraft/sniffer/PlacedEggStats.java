package cn.yhnsoft.sniffercraft.sniffer;

import java.util.HashMap;
import java.util.Map;
import java.util.Collections;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/**
 * Remembers which sniffer egg blocks were placed from an egg item that carried traits, because the
 * vanilla egg block cannot store extra data. The entry is consumed when that egg hatches.
 */
public final class PlacedEggStats extends SavedData {
    private static final String DATA_NAME = "sniffercraft_placed_sniffer_eggs";
    private static final String ENTRIES = "Eggs";
    private static final String X = "X";
    private static final String Y = "Y";
    private static final String Z = "Z";
    private static final String STATS = "Stats";

    private final Map<BlockPos, SnifferStats> eggs = new HashMap<>();

    public static PlacedEggStats get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(PlacedEggStats::load, PlacedEggStats::new, DATA_NAME);
    }

    public void remember(BlockPos pos, SnifferStats stats) {
        if (!stats.equals(eggs.put(pos.immutable(), stats))) {
            setDirty();
        }
    }

    @Nullable
    public SnifferStats get(BlockPos pos) {
        return eggs.get(pos);
    }

    public Map<BlockPos, SnifferStats> snapshot() {
        return Collections.unmodifiableMap(new HashMap<>(eggs));
    }

    @Nullable
    public SnifferStats take(BlockPos pos) {
        SnifferStats stats = eggs.remove(pos);
        if (stats != null) {
            setDirty();
        }
        return stats;
    }

    public void forget(BlockPos pos) {
        if (eggs.remove(pos) != null) {
            setDirty();
        }
    }

    public static PlacedEggStats load(CompoundTag tag) {
        PlacedEggStats data = new PlacedEggStats();
        ListTag entries = tag.getList(ENTRIES, Tag.TAG_COMPOUND);
        for (int index = 0; index < entries.size(); ++index) {
            CompoundTag entry = entries.getCompound(index);
            BlockPos pos = new BlockPos(entry.getInt(X), entry.getInt(Y), entry.getInt(Z));
            data.eggs.put(pos, SnifferStats.read(entry.getCompound(STATS)));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag entries = new ListTag();
        eggs.forEach((pos, stats) -> {
            CompoundTag entry = new CompoundTag();
            entry.putInt(X, pos.getX());
            entry.putInt(Y, pos.getY());
            entry.putInt(Z, pos.getZ());
            entry.put(STATS, stats.save());
            entries.add(entry);
        });
        tag.put(ENTRIES, entries);
        return tag;
    }
}
