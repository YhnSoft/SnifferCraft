package cn.yhnsoft.sniffercraft.incubator;

import cn.yhnsoft.sniffercraft.GameplayConfig;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Upgrade card whose effects follow the incubator configuration. */
public final class SpeedCardItem extends Item {
    public SpeedCardItem() {
        super(new Item.Properties());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.sniffercraft.speed_card.speed", GameplayConfig.CARD_SPEED.get()).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.sniffercraft.speed_card.power", GameplayConfig.CARD_POWER.get()).withStyle(ChatFormatting.RED));
        tooltip.add(Component.translatable("item.sniffercraft.speed_card.stack", GameplayConfig.CARD_LIMIT.get()).withStyle(ChatFormatting.GRAY));
    }
}
