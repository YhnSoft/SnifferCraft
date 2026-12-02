package cn.yhnsoft.sniffercraft.sniffer;

import cn.yhnsoft.sniffercraft.GameplayConfigSync;
import cn.yhnsoft.sniffercraft.SnifferCraft;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Synchronizes placed egg traits to clients because vanilla sniffer eggs have no block entity. */
public final class SnifferEggNetwork {
    private static final String PROTOCOL = "3";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(SnifferCraft.MODID, "egg_traits"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
    private static boolean registered;

    private SnifferEggNetwork() {}

    public static void register() {
        if (!registered) {
            CHANNEL.registerMessage(0, EggUpdate.class, EggUpdate::encode, EggUpdate::decode, EggUpdate::handle);
            GameplayConfigSync.register(CHANNEL, 1);
            registered = true;
        }
    }

    public static void syncGameplayConfig(ServerPlayer player) {
        GameplayConfigSync.send(CHANNEL, player);
    }

    public static void update(ServerLevel level, BlockPos pos, SnifferStats stats) {
        CHANNEL.send(PacketDistributor.DIMENSION.with(level::dimension),
                new EggUpdate(level.dimension().location(), false, pos, stats));
    }

    public static void remove(ServerLevel level, BlockPos pos) {
        CHANNEL.send(PacketDistributor.DIMENSION.with(level::dimension),
                new EggUpdate(level.dimension().location(), false, pos, null));
    }

    public static void syncDimension(ServerPlayer player, ServerLevel level) {
        ResourceLocation dimension = level.dimension().location();
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new EggUpdate(dimension, true, null, null));
        PlacedEggStats.get(level).snapshot().forEach((pos, stats) -> CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player), new EggUpdate(dimension, false, pos, stats)));
    }

    private record EggUpdate(ResourceLocation dimension, boolean clear, BlockPos pos, SnifferStats stats) {
        private static void encode(EggUpdate message, FriendlyByteBuf buffer) {
            buffer.writeResourceLocation(message.dimension);
            buffer.writeBoolean(message.clear);
            if (!message.clear) {
                buffer.writeBlockPos(message.pos);
                buffer.writeBoolean(message.stats != null);
                if (message.stats != null) {
                    buffer.writeVarInt(message.stats.yield());
                    buffer.writeVarInt(message.stats.productionSpeed());
                    buffer.writeVarInt(message.stats.growthSpeed());
                    buffer.writeResourceLocation(message.stats.product());
                }
            }
        }

        private static EggUpdate decode(FriendlyByteBuf buffer) {
            ResourceLocation dimension = buffer.readResourceLocation();
            boolean clear = buffer.readBoolean();
            if (clear) {
                return new EggUpdate(dimension, true, null, null);
            }
            BlockPos pos = buffer.readBlockPos();
            SnifferStats stats = buffer.readBoolean()
                    ? new SnifferStats(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
                            buffer.readResourceLocation()) : null;
            return new EggUpdate(dimension, false, pos, stats);
        }

        private static void handle(EggUpdate message, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> {
                if (context.getDirection().getReceptionSide().isClient()) {
                    ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, message.dimension);
                    if (message.clear) {
                        SnifferEggClientCache.clear(key);
                    } else if (message.stats == null) {
                        SnifferEggClientCache.remove(key, message.pos);
                    } else {
                        SnifferEggClientCache.put(key, message.pos, message.stats);
                    }
                }
            });
            context.setPacketHandled(true);
        }
    }
}
