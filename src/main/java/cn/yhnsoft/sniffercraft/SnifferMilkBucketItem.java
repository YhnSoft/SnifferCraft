package cn.yhnsoft.sniffercraft;

import cn.yhnsoft.sniffercraft.sniffer.SnifferProducts;
import cn.yhnsoft.sniffercraft.sniffer.SnifferStats;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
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
    private enum MilkKind {
        PLAIN(GameplayConfig.DRINK_PLAIN, GameplayConfig.PLAIN_EFFECTS),
        DYE(GameplayConfig.DRINK_DYE, GameplayConfig.DYE_EFFECTS),
        MATERIAL(GameplayConfig.DRINK_MATERIAL, GameplayConfig.MATERIAL_EFFECTS),
        STRANGE(GameplayConfig.DRINK_STRANGE, GameplayConfig.STRANGE_EFFECTS);

        private final Supplier<Boolean> drinkable;
        private final Supplier<List<? extends String>> effects;

        MilkKind(Supplier<Boolean> drinkable, Supplier<List<? extends String>> effects) {
            this.drinkable = drinkable;
            this.effects = effects;
        }
    }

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
        if (feedback != null) tooltip.add(feedback.description());
        MilkKind kind = kind(stack);
        if (!kind.drinkable.get()) {
            tooltip.add(Component.translatable("item.sniffercraft.milk.not_drinkable"));
        } else {
            for (String line : kind.effects.get()) {
                effect(line).ifPresent(effect -> tooltip.add(Component.translatable(
                        "item.sniffercraft.milk.effect", effect.getEffect().getDisplayName(),
                        effect.getAmplifier() + 1, effect.getDuration())));
            }
        }
        if (kind == MilkKind.MATERIAL && GameplayConfig.ENABLE_FEED.get()) {
            tooltip.add(Component.translatable("item.sniffercraft.material_milk.tooltip",
                    Component.literal(java.text.NumberFormat.getPercentInstance().format(GameplayConfig.FEED_CHANCE.get()))));
        }
    }

    private static MilkKind kind(ItemStack stack) {
        if (SnifferMilk.getFeedback(stack) != null) return MilkKind.STRANGE;
        ResourceLocation product = SnifferMilk.getProduct(stack);
        if (SnifferStats.DEFAULT_PRODUCT.equals(product)) return MilkKind.PLAIN;
        return SnifferProducts.dyeIndex(product) >= 0 ? MilkKind.DYE : MilkKind.MATERIAL;
    }

    private static Optional<MobEffectInstance> effect(String line) {
        String[] parts = line.split(",", -1);
        if (parts.length != 3) return Optional.empty();
        ResourceLocation id = ResourceLocation.tryParse(parts[0].trim());
        if (id == null) return Optional.empty();
        try {
            int ticks = Integer.parseInt(parts[1].trim());
            int amplifier = Integer.parseInt(parts[2].trim());
            if (ticks < 1 || amplifier < 0 || amplifier > 255) return Optional.empty();
            return BuiltInRegistries.MOB_EFFECT.getOptional(id).map(effect -> new MobEffectInstance(effect, ticks, amplifier));
        } catch (NumberFormatException ignored) {
            return Optional.empty();
        }
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return kind(stack).drinkable.get() ? GameplayConfig.DRINK_TICKS.get() : 0;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return kind(stack).drinkable.get() ? UseAnim.DRINK : UseAnim.NONE;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        return kind(stack).drinkable.get() ? ItemUtils.startUsingInstantly(level, player, hand)
                : InteractionResultHolder.fail(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity drinker) {
        MilkKind kind = kind(stack);
        if (!kind.drinkable.get()) return stack;
        if (!level.isClientSide) {
            for (String line : kind.effects.get()) effect(line).ifPresent(drinker::addEffect);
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
