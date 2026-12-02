package cn.yhnsoft.sniffercraft;

import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class GameplayConfigSync {
    private GameplayConfigSync() {}

    public static void register(SimpleChannel channel, int id) {
        channel.messageBuilder(ConfigUpdate.class, id, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((message, buffer) -> buffer.writeByteArray(message.toml()))
                .decoder(buffer -> new ConfigUpdate(buffer.readByteArray()))
                .consumerNetworkThread(GameplayConfigSync::receive)
                .add();
    }

    public static void send(SimpleChannel channel, ServerPlayer player) {
        if (!player.connection.connection.isMemoryConnection()) {
            channel.send(PacketDistributor.PLAYER.with(() -> player), new ConfigUpdate(MaterialConfig.encodeLocal()));
        }
    }

    private static void receive(ConfigUpdate message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        if (!context.getNetworkManager().isMemoryConnection()) {
            // The next packet can decode trait values using the new limits.
            MaterialConfig.acceptRemote(message.toml());
        }
        context.setPacketHandled(true);
    }

    private record ConfigUpdate(byte[] toml) {}

    @Mod.EventBusSubscriber(modid = SnifferCraft.MODID, value = Dist.CLIENT)
    public static final class ClientEvents {
        @SubscribeEvent
        public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            MaterialConfig.clearRemote();
        }
    }
}
