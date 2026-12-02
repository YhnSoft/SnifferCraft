package cn.yhnsoft.sniffercraft.jade;

import cn.yhnsoft.sniffercraft.SnifferCraft;
import cn.yhnsoft.sniffercraft.sniffer.SnifferStats;
import cn.yhnsoft.sniffercraft.sniffer.SnifferProducts;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/** Shows the three sniffer traits on a sniffed sniffer. */
public enum SnifferComponent implements IEntityComponentProvider {
    INSTANCE;

    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(SnifferCraft.MODID, "sniffer_traits");
    private static final ResourceLocation DATA_UID = ResourceLocation.fromNamespaceAndPath(SnifferCraft.MODID, "sniffer_traits_data");
    private static final String YIELD = "YieldValue";
    private static final String PRODUCTION = "ProductionSpeed";
    private static final String GROWTH = "GrowthSpeed";

    @Override
    public ResourceLocation getUid() {
        return UID;
    }

    @Override
    public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
        CompoundTag data = accessor.getServerData();
        if (!data.contains(YIELD)) {
            return;
        }
        tooltip.add(Component.translatable("jade.sniffercraft.sniffer.traits").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("jade.sniffercraft.sniffer.product",
                SnifferProducts.displayName(net.minecraft.resources.ResourceLocation.tryParse(data.getString("Product"))))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("jade.sniffercraft.sniffer.yield", data.getInt(YIELD))
                .withStyle(ChatFormatting.DARK_GREEN));
        tooltip.add(Component.translatable("jade.sniffercraft.sniffer.production", data.getInt(PRODUCTION))
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("jade.sniffercraft.sniffer.growth", data.getInt(GROWTH))
                .withStyle(ChatFormatting.GOLD));
    }

    /** Traits are stored in the entity's persistent data, which is server only, so send it along. */
    enum ServerData implements IServerDataProvider<EntityAccessor> {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return DATA_UID;
        }

        @Override
        public void appendServerData(CompoundTag data, EntityAccessor accessor) {
            SnifferStats stats = SnifferStats.ofEntity(accessor.getEntity());
            data.putInt(YIELD, stats.yield());
            data.putInt(PRODUCTION, stats.productionSpeed());
            data.putInt(GROWTH, stats.growthSpeed());
            data.putString("Product", stats.product().toString());
        }

    }
}
