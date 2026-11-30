package cn.yhnsoft;

import cn.yhnsoft.sniffer.SnifferProducts;
import cn.yhnsoft.sniffer.SnifferStats;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Changes a sniffer's milk product while preserving its other traits. */
public final class MutationCatalystItem extends Item {
    private static final String TARGET_PRODUCT_TAG = "TargetProduct";

    public MutationCatalystItem(Properties properties) {
        super(properties);
    }

    static ItemStack createFor(ResourceLocation product) {
        ItemStack catalyst = SnifferCraft.MUTATION_CATALYST.get().getDefaultInstance();
        catalyst.getOrCreateTag().putString(TARGET_PRODUCT_TAG, product.toString());
        return catalyst;
    }

    @Nullable
    private static ResourceLocation targetProduct(ItemStack stack) {
        if (!stack.is(SnifferCraft.MUTATION_CATALYST.get())) return null;
        var tag = stack.getTag();
        if (tag == null || !tag.contains(TARGET_PRODUCT_TAG, Tag.TAG_STRING)) return null;
        return SnifferProducts.normalize(ResourceLocation.tryParse(tag.getString(TARGET_PRODUCT_TAG)));
    }

    @Override
    public Component getName(ItemStack stack) {
        ResourceLocation product = targetProduct(stack);
        if (product == null) return super.getName(stack);

        Component material = SnifferStats.DEFAULT_PRODUCT.equals(product)
                ? SnifferMilk.getFluidName(product) : SnifferProducts.compoundMaterialName(product);
        return Component.translatable("item.sniffercraft.mutation_catalyst.targeted", material);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target,
            net.minecraft.world.InteractionHand hand) {
        if (!(target instanceof Sniffer sniffer)) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide) {
            SnifferStats current = SnifferStats.ofEntity(sniffer);
            ResourceLocation product = targetProduct(stack);
            if (product == null) {
                product = SnifferProducts.randomCatalystProduct(player.level().getRandom());
            }
            current.withProduct(product).writeToEntity(sniffer);
            player.level().playSound(null, sniffer, SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 0.8F, 1.2F);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        ResourceLocation product = targetProduct(stack);
        var description = product == null
                ? Component.translatable("item.sniffercraft.mutation_catalyst.tooltip")
                : Component.translatable("item.sniffercraft.mutation_catalyst.targeted.tooltip",
                        SnifferMilk.getFluidName(product));
        tooltip.add(description.withStyle(ChatFormatting.GRAY));
    }
}
