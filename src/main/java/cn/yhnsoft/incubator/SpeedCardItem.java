package cn.yhnsoft.incubator;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Upgrade card for the sniffer incubator. Each installed card doubles the hatch speed and raises the
 * draw to 1.5x the previous one, so the machine still needs real FE infrastructure to keep up.
 */
public final class SpeedCardItem extends Item {
    public SpeedCardItem() {
        super(new Item.Properties());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.sniffercraft.speed_card.speed").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.sniffercraft.speed_card.power").withStyle(ChatFormatting.RED));
        tooltip.add(Component.translatable("item.sniffercraft.speed_card.stack").withStyle(ChatFormatting.GRAY));
    }
}
