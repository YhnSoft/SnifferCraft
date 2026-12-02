package cn.yhnsoft.sniffercraft.jade;

import cn.yhnsoft.sniffercraft.SnifferCraft;
import cn.yhnsoft.sniffercraft.sniffer.SnifferEggClientCache;
import cn.yhnsoft.sniffercraft.sniffer.SnifferStats;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/** Shows inherited traits on placed sniffer eggs, whose data is kept in level SavedData. */
public enum SnifferEggBlockComponent implements IBlockComponentProvider {
    INSTANCE;

    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(SnifferCraft.MODID, "sniffer_egg_traits");

    @Override
    public ResourceLocation getUid() {
        return UID;
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        SnifferStats stats = SnifferEggClientCache.get(accessor.getLevel().dimension(), accessor.getPosition());
        if (stats == null) {
            return;
        }
        tooltip.add(Component.translatable("jade.sniffercraft.sniffer.traits").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("jade.sniffercraft.sniffer.yield", stats.yield())
                .withStyle(ChatFormatting.DARK_GREEN));
        tooltip.add(Component.translatable("jade.sniffercraft.sniffer.production", stats.productionSpeed())
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("jade.sniffercraft.sniffer.growth", stats.growthSpeed())
                .withStyle(ChatFormatting.GOLD));
    }
}
