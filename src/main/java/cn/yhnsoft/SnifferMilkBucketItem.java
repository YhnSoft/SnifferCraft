package cn.yhnsoft;

import net.minecraft.advancements.CriteriaTriggers;
import cn.yhnsoft.sniffer.SnifferStats;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.capability.wrappers.FluidBucketWrapper;
import org.jetbrains.annotations.Nullable;

final class SnifferMilkBucketItem extends Item {
    private static final int DRINK_DURATION = 32;
    private static final int REGENERATION_DURATION = 6 * 20;
    private static final int RESISTANCE_DURATION = 10 * 20;
    private static final int WITHER_DURATION = 10 * 20;

    SnifferMilkBucketItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        if (SnifferMilk.getFeedback(stack) != null) return SnifferMilk.strangeMilkName();
        ResourceLocation product = SnifferMilk.getProduct(stack);
        if (SnifferStats.DEFAULT_PRODUCT.equals(product)) {
            return super.getName(stack);
        }
        return SnifferMilk.getCompoundName(product);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        var feedback = SnifferMilk.getFeedback(stack);
        if (feedback != null) {
            tooltip.add(feedback.description());
            tooltip.add(Component.translatable("item.sniffercraft.strange_milk.tooltip", WITHER_DURATION / 20));
        } else if (SnifferMilk.isMaterialMilk(stack)) {
            tooltip.add(Component.translatable("item.sniffercraft.material_milk.tooltip"));
        }
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return SnifferMilk.isMaterialMilk(stack) ? 0 : DRINK_DURATION;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return SnifferMilk.isMaterialMilk(stack) ? UseAnim.NONE : UseAnim.DRINK;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        return SnifferMilk.isMaterialMilk(stack) ? InteractionResultHolder.fail(stack)
                : ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity drinker) {
        if (SnifferMilk.isMaterialMilk(stack)) return stack;
        if (!level.isClientSide) {
            if (SnifferMilk.getFeedback(stack) != null) {
                drinker.addEffect(new MobEffectInstance(MobEffects.WITHER, WITHER_DURATION));
            } else {
                drinker.addEffect(new MobEffectInstance(MobEffects.REGENERATION, REGENERATION_DURATION));
                drinker.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, RESISTANCE_DURATION));
            }
            if (drinker instanceof ServerPlayer player) {
                CriteriaTriggers.CONSUME_ITEM.trigger(player, stack);
                player.awardStat(Stats.ITEM_USED.get(this));
            }
        }

        if (drinker instanceof Player player && !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return stack.isEmpty() ? new ItemStack(Items.BUCKET) : stack;
    }

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return new FluidBucketWrapper(stack) {
            @Override
            public FluidStack getFluid() {
                return getContainer().is(SnifferMilkBucketItem.this)
                        ? SnifferMilk.createFluid(getContainer(), FluidType.BUCKET_VOLUME)
                        : FluidStack.EMPTY;
            }
        };
    }
}
