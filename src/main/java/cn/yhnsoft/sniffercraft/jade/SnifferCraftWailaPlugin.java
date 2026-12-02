package cn.yhnsoft.sniffercraft.jade;

import cn.yhnsoft.sniffercraft.SnifferCraft;
import cn.yhnsoft.sniffercraft.incubator.IncubatorBlock;
import cn.yhnsoft.sniffercraft.incubator.IncubatorBlockEntity;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/** Jade overlay for the incubator and for sniffer traits. Discovered through the WailaPlugin annotation. */
@WailaPlugin(SnifferCraft.MODID)
public final class SnifferCraftWailaPlugin implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(IncubatorComponent.ServerData.INSTANCE, IncubatorBlockEntity.class);
        registration.registerEntityDataProvider(SnifferComponent.ServerData.INSTANCE, Sniffer.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(IncubatorComponent.INSTANCE, IncubatorBlock.class);
        registration.registerEntityComponent(SnifferComponent.INSTANCE, Sniffer.class);
        registration.registerBlockComponent(SnifferEggBlockComponent.INSTANCE,
                net.minecraft.world.level.block.SnifferEggBlock.class);
    }
}
