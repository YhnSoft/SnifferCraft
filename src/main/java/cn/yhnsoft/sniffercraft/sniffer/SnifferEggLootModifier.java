package cn.yhnsoft.sniffercraft.sniffer;

import cn.yhnsoft.sniffercraft.GameplayConfig;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

/**
 * Gives archaeology sniffer eggs their random traits. Applied through a global loot modifier so the
 * vanilla loot tables stay untouched and other mods can still modify them.
 */
public final class SnifferEggLootModifier extends LootModifier {
    public static final Codec<SnifferEggLootModifier> CODEC = RecordCodecBuilder.create(instance ->
            codecStart(instance).apply(instance, SnifferEggLootModifier::new));

    public SnifferEggLootModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        if (!GameplayConfig.TRAITS_ENABLED.get() || !GameplayConfig.ARCHAEOLOGY_ENABLED.get()) return generatedLoot;
        for (ItemStack stack : generatedLoot) {
            if (stack.is(Items.SNIFFER_EGG) && SnifferStats.fromItem(stack) == null) {
                SnifferStats.randomEgg(context.getRandom()).writeToItem(stack);
            }
        }
        return generatedLoot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
