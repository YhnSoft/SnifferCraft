package cn.yhnsoft.sniffercraft.sniffer;

import cn.yhnsoft.sniffercraft.GameplayConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * The three heritable sniffer traits, with 1 corresponding to vanilla behavior.
 */
public record SnifferStats(int yield, int productionSpeed, int growthSpeed, ResourceLocation product) {
    public static final ResourceLocation DEFAULT_PRODUCT =
            ResourceLocation.fromNamespaceAndPath("sniffercraft", "sniffer_milk");

    public SnifferStats(int yield, int productionSpeed, int growthSpeed) {
        this(yield, productionSpeed, growthSpeed, DEFAULT_PRODUCT);
    }

    private static final String ROOT = "SnifferStats";
    private static final String YIELD = "Yield";
    private static final String PRODUCTION = "ProductionSpeed";
    private static final String GROWTH = "GrowthSpeed";

    public SnifferStats {
        int max = GameplayConfig.TRAIT_MAX.get();
        int min = Math.min(GameplayConfig.TRAIT_MIN.get(), max);
        yield = Mth.clamp(yield, min, max);
        productionSpeed = Mth.clamp(productionSpeed, min, max);
        growthSpeed = Mth.clamp(growthSpeed, min, max);
        product = product == null ? DEFAULT_PRODUCT : product;
    }

    public static SnifferStats defaults() {
        int value = GameplayConfig.TRAIT_DEFAULT.get();
        return new SnifferStats(value, value, value);
    }

    public int eggsPerBreeding() {
        int step = GameplayConfig.EGGS_STEP.get();
        int extra = step > 0 ? yield / step : 0;
        return Math.min(GameplayConfig.EGGS_LIMIT.get(), GameplayConfig.EGGS_BASE.get() + extra);
    }

    public static SnifferStats randomEgg(RandomSource random) {
        return new SnifferStats(roll(random), roll(random), roll(random), SnifferProducts.randomArchaeologyProduct(random));
    }

    static SnifferStats inherit(SnifferStats first, SnifferStats second, RandomSource random, int fedParents) {
        return new SnifferStats(
                inheritedValue(first.yield, second.yield, random, fedParents),
                inheritedValue(first.productionSpeed, second.productionSpeed, random, fedParents),
                inheritedValue(first.growthSpeed, second.growthSpeed, random, fedParents),
                first.product);
    }

    public SnifferStats withProduct(ResourceLocation newProduct) {
        return new SnifferStats(yield, productionSpeed, growthSpeed, newProduct);
    }

    private static int inheritedValue(int first, int second, RandomSource random, int fedParents) {
        int average = (first + second + 1) / 2;
        int min = fedParents > 0 ? GameplayConfig.SALAD_MIN.get() : GameplayConfig.BREED_MIN.get();
        int max = fedParents > 0 ? GameplayConfig.SALAD_MAX.get() : GameplayConfig.BREED_MAX.get();
        int shift = fedParents == 2 ? GameplayConfig.SALAD_DOUBLE.get()
                : randomBetween(random, min, max);
        return average + shift;
    }

    private static int roll(RandomSource random) {
        return randomBetween(random, GameplayConfig.EGG_MIN.get(), GameplayConfig.EGG_MAX.get());
    }

    private static int randomBetween(RandomSource random, int first, int second) {
        return Math.min(first, second) + random.nextInt(Math.abs(first - second) + 1);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt(YIELD, yield);
        tag.putInt(PRODUCTION, productionSpeed);
        tag.putInt(GROWTH, growthSpeed);
        tag.putString("Product", product.toString());
        return tag;
    }

    static SnifferStats read(@Nullable CompoundTag tag) {
        if (tag == null || tag.isEmpty()) return defaults();
        ResourceLocation product = tag.contains("Product", Tag.TAG_STRING)
                ? SnifferProducts.normalize(ResourceLocation.tryParse(tag.getString("Product"))) : DEFAULT_PRODUCT;
        return new SnifferStats(tag.getInt(YIELD), tag.getInt(PRODUCTION), tag.getInt(GROWTH), product);
    }

    /** Stats carried by an item stack, or {@code null} for a plain vanilla egg. */
    @Nullable
    public static SnifferStats fromItem(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(ROOT, Tag.TAG_COMPOUND)) {
            return null;
        }
        return read(tag.getCompound(ROOT));
    }

    /** Every egg counts as 1/1/1 until something gives it other values. */
    public static SnifferStats ofItem(ItemStack stack) {
        SnifferStats stats = fromItem(stack);
        return stats == null ? defaults() : stats;
    }

    public void writeToItem(ItemStack stack) {
        stack.getOrCreateTag().put(ROOT, save());
    }

    public static SnifferStats ofEntity(Entity entity) {
        return read(entity.getPersistentData().getCompound(ROOT));
    }

    public void writeToEntity(Entity entity) {
        entity.getPersistentData().put(ROOT, save());
    }
}
