package cn.yhnsoft.sniffercraft.separator;

import cn.yhnsoft.sniffercraft.GameplayConfig;
import cn.yhnsoft.sniffercraft.sniffer.SnifferProducts;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

record SeparationRecipe(Item solid, int count, @Nullable ResourceLocation fluid,
                        int inputMb, int outputMb, int powerPerTick, int processTicks) {
    @Nullable
    static SeparationRecipe find(ResourceLocation product) {
        Item material = SnifferProducts.separationItem(product);
        if (material == Items.AIR) return null;
        String productId = product.toString();
        UnmodifiableConfig fallback = null;
        for (UnmodifiableConfig row : GameplayConfig.SEPARATION_RECIPES.get()) {
            Object input = row.getRaw("input");
            if (productId.equals(input)) return fromConfig(row, material);
            if ("@compounds".equals(input) && fallback == null) fallback = row;
        }
        return fallback == null ? null : fromConfig(fallback, material);
    }

    @Nullable
    private static SeparationRecipe fromConfig(UnmodifiableConfig row, Item material) {
        if (Boolean.FALSE.equals(row.getRaw("enabled"))) return null;
        try {
            Item solid = solid(row.getRaw("solid"), material);
            Object fluidId = row.getRaw("fluid");
            ResourceLocation fluid = "none".equals(fluidId) ? null : SnifferProducts.availableProduct(id(fluidId));
            if (fluid == null && !"none".equals(fluidId)) return null;
            return new SeparationRecipe(solid, number(row, "count", GameplayConfig.SEPARATOR_SOLID.get(), 0, 64),
                    fluid, number(row, "inputMb", GameplayConfig.SEPARATOR_INPUT.get(), 1, Short.MAX_VALUE),
                    number(row, "outputMb", GameplayConfig.SEPARATOR_OUTPUT.get(), 0, Short.MAX_VALUE),
                    number(row, "powerPerTick", GameplayConfig.SEPARATOR_POWER.get(), 0, Short.MAX_VALUE),
                    number(row, "processTicks", GameplayConfig.SEPARATOR_TIME.get(), 1, Short.MAX_VALUE));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static Item solid(Object value, Item material) {
        if ("none".equals(value)) return Items.AIR;
        if ("@material".equals(value)) return material;
        return BuiltInRegistries.ITEM.getOptional(id(value)).orElseThrow(IllegalArgumentException::new);
    }

    private static ResourceLocation id(Object value) {
        ResourceLocation id = value instanceof String text ? ResourceLocation.tryParse(text) : null;
        if (id == null || id.getPath().isEmpty()) throw new IllegalArgumentException();
        return id;
    }

    private static int number(UnmodifiableConfig row, String key, int fallback, int minimum, int maximum) {
        Object value = row.getRaw(key);
        if (value == null) return fallback;
        if (value instanceof Number number) {
            int result = number.intValue();
            if (result == number.doubleValue() && result >= minimum && result <= maximum) return result;
        }
        throw new IllegalArgumentException(key);
    }

    ItemStack solidStack() {
        return new ItemStack(solid, Math.min(count, solid.getMaxStackSize()));
    }
}
