package cn.yhnsoft.sniffercraft.jade;

import cn.yhnsoft.sniffercraft.GameplayConfig;
import cn.yhnsoft.sniffercraft.SnifferCraft;
import cn.yhnsoft.sniffercraft.incubator.IncubatorBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/** Shows the incubator's buffer, installed cards and whether an egg is waiting above it. */
public enum IncubatorComponent implements IBlockComponentProvider {
    INSTANCE;

    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(SnifferCraft.MODID, "sniffer_incubator");
    private static final ResourceLocation DATA_UID = ResourceLocation.fromNamespaceAndPath(SnifferCraft.MODID, "sniffer_incubator_data");
    private static final String ENERGY = "Energy";
    private static final String CARDS = "Cards";
    private static final String SPEED = "Speed";
    private static final String POWER = "Power";
    private static final String EGG = "EggAbove";

    @Override
    public ResourceLocation getUid() {
        return UID;
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        CompoundTag data = accessor.getServerData();
        if (!data.contains(ENERGY)) {
            return;
        }
        tooltip.add(Component.translatable("jade.sniffercraft.incubator.energy",
                data.getInt(ENERGY), GameplayConfig.INCUBATOR_CAPACITY.get()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("jade.sniffercraft.incubator.cards",
                data.getInt(CARDS), data.getInt(SPEED), data.getInt(POWER)).withStyle(ChatFormatting.AQUA));
        if (data.getBoolean(EGG)) {
            tooltip.add(Component.translatable("jade.sniffercraft.incubator.egg.present")
                    .withStyle(ChatFormatting.GREEN));
        } else {
            tooltip.add(Component.translatable("jade.sniffercraft.incubator.egg.absent")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** The stored energy only lives on the server, so it is sent along with the tooltip request. */
    enum ServerData implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return DATA_UID;
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (!(accessor.getBlockEntity() instanceof IncubatorBlockEntity incubator)) {
                return;
            }
            int cards = incubator.cardCount();
            data.putInt(ENERGY, incubator.getEnergyStored());
            data.putInt(CARDS, cards);
            data.putInt(SPEED, IncubatorBlockEntity.speedMultiplier(cards));
            data.putInt(POWER, IncubatorBlockEntity.powerPerTick(cards));
            data.putBoolean(EGG, accessor.getLevel().getBlockState(accessor.getPosition().above()).is(Blocks.SNIFFER_EGG));
        }

    }
}
