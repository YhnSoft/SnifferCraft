package cn.yhnsoft.sniffer;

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
    public static final int MINIMUM = 1;
    public static final int MAXIMUM = 100;
    public static final ResourceLocation DEFAULT_PRODUCT =
            ResourceLocation.fromNamespaceAndPath("sniffercraft", "sniffer_milk");
    public static final SnifferStats VANILLA = new SnifferStats(MINIMUM, MINIMUM, MINIMUM, DEFAULT_PRODUCT);

    public SnifferStats(int yield, int productionSpeed, int growthSpeed) {
        this(yield, productionSpeed, growthSpeed, DEFAULT_PRODUCT);
    }

    /** Archaeology eggs roll each trait independently in this range. */
    public static final int EGG_MIN = 1;
    public static final int EGG_MAX = 3;
    /** A child averages its parents and then shifts by this much, clamped to {@link #MINIMUM}. */
    public static final int BREED_MIN = -3;
    public static final int BREED_MAX = 5;
    private static final int DOUBLE_SALAD_BONUS = 6;

    private static final String ROOT = "SnifferStats";
    private static final String YIELD = "Yield";
    private static final String PRODUCTION = "ProductionSpeed";
    private static final String GROWTH = "GrowthSpeed";

    public SnifferStats {
        yield = Mth.clamp(yield, MINIMUM, MAXIMUM);
        productionSpeed = Mth.clamp(productionSpeed, MINIMUM, MAXIMUM);
        growthSpeed = Mth.clamp(growthSpeed, MINIMUM, MAXIMUM);
        product = product == null ? DEFAULT_PRODUCT : product;
    }

    public boolean isVanilla() {
        return this.equals(VANILLA);
    }

    public int eggsPerBreeding() {
        return 1 + yield / 10;
    }

    public static SnifferStats randomEgg(RandomSource random) {
        return new SnifferStats(roll(random), roll(random), roll(random), SnifferProducts.random(random));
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
        int minimumShift = fedParents > 0 ? 0 : BREED_MIN;
        int shift = fedParents == 2 ? DOUBLE_SALAD_BONUS
                : minimumShift + random.nextInt(BREED_MAX - minimumShift + 1);
        return average + shift;
    }

    private static int roll(RandomSource random) {
        return EGG_MIN + random.nextInt(EGG_MAX - EGG_MIN + 1);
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
        if (tag == null) {
            return VANILLA;
        }
        ResourceLocation product = ResourceLocation.tryParse(tag.getString("Product"));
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
        return stats == null ? VANILLA : stats;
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
