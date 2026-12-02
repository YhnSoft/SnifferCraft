package cn.yhnsoft.sniffercraft.alchemy;

import cn.yhnsoft.sniffercraft.GameplayConfig;
import cn.yhnsoft.sniffercraft.sniffer.SnifferProducts;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.IntStream;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

final class AlchemyRecipe {
    static final int SIZE = 4;

    private AlchemyRecipe() {}

    private static Map<ResourceLocation, List<ResourceLocation>> configuredRecipes(List<? extends String> entries) {
        Map<ResourceLocation, List<ResourceLocation>> recipes = new LinkedHashMap<>();
        for (String entry : entries) {
            String[] fields = entry.split("=", 2);
            if (fields.length != 2) continue;
            ResourceLocation target = product(fields[0]);
            if (target == null || !SnifferProducts.canAlchemyProduce(target)) continue;
            List<ResourceLocation> ingredients = Arrays.stream(fields[1].split(",", -1))
                    .map(AlchemyRecipe::product).toList();
            if (ingredients.size() == SIZE && ingredients.stream().noneMatch(Objects::isNull)) {
                recipes.put(target, ingredients);
            }
        }
        return recipes;
    }

    @Nullable
    private static ResourceLocation product(String id) {
        return SnifferProducts.availableProduct(ResourceLocation.tryParse(id.trim()));
    }

    private static List<ResourceLocation> seededInputs() {
        List<? extends String> configured = GameplayConfig.ALCHEMY_INPUTS.get();
        if (configured.isEmpty()) {
            configured = GameplayConfig.ALCHEMY_PALETTE.get();
        }
        return configured.stream().map(AlchemyRecipe::product).filter(Objects::nonNull).distinct().toList();
    }

    private static boolean isSeededTarget(ResourceLocation target) {
        for (String entry : GameplayConfig.ALCHEMY_TARGETS.get()) {
            if (entry.equals("@materials")) {
                if (SnifferProducts.dyeIndex(target) < 0) return true;
            } else if (target.equals(product(entry))) {
                return true;
            }
        }
        return false;
    }

    static boolean acceptsInput(ResourceLocation product) {
        return GameplayConfig.ALCHEMY_ENABLED.get()
                && (GameplayConfig.ALCHEMY_SEEDED.get() && !GameplayConfig.ALCHEMY_TARGETS.get().isEmpty()
                    && seededInputs().contains(product)
                || GameplayConfig.ALCHEMY_DYE_RECIPE.get() && usesInput(GameplayConfig.ALCHEMY_DYE_RECIPES.get(), product)
                || usesInput(GameplayConfig.ALCHEMY_FIXED.get(), product));
    }

    private static boolean usesInput(List<? extends String> entries, ResourceLocation product) {
        return configuredRecipes(entries).values().stream().anyMatch(recipe -> recipe.contains(product));
    }

    @Nullable
    static List<ResourceLocation> expected(long seed, ResourceLocation product) {
        if (!SnifferProducts.canAlchemyProduce(product)) return null;
        List<ResourceLocation> fixed = configuredRecipes(GameplayConfig.ALCHEMY_FIXED.get()).get(product);
        if (fixed != null) return fixed;
        if (GameplayConfig.ALCHEMY_DYE_RECIPE.get()) {
            List<ResourceLocation> baseline = configuredRecipes(GameplayConfig.ALCHEMY_DYE_RECIPES.get()).get(product);
            if (baseline != null) return baseline;
        }
        if (!GameplayConfig.ALCHEMY_SEEDED.get() || !isSeededTarget(product)) return null;
        List<ResourceLocation> palette = seededInputs();
        if (palette.isEmpty()) return null;
        String recipeKey = GameplayConfig.ALCHEMY_SALT.get() + ":" + seed + ":" + product;
        long recipeBits = UUID.nameUUIDFromBytes(recipeKey.getBytes(StandardCharsets.UTF_8)).getLeastSignificantBits();
        if (GameplayConfig.ALCHEMY_INPUTS.get().isEmpty() && palette.size() == SnifferProducts.dyeCount()) {
            return IntStream.range(0, SIZE).mapToObj(slot -> palette.get((int) (recipeBits >>> (slot * 4) & 15))).toList();
        }
        return IntStream.range(0, SIZE)
                .mapToObj(slot -> palette.get((int) (recipeBits >>> (slot * 16) & 0xffff) % palette.size())).toList();
    }

    static AlchemyFeedback evaluate(List<ResourceLocation> expected, ResourceLocation[] supplied) {
        Map<ResourceLocation, Integer> remainingExpected = new HashMap<>();
        Map<ResourceLocation, Integer> remainingSupplied = new HashMap<>();
        int blue = 0;
        for (int slot = 0; slot < SIZE; slot++) {
            ResourceLocation ingredient = expected.get(slot);
            if (ingredient.equals(supplied[slot])) {
                blue++;
            } else {
                remainingExpected.merge(ingredient, 1, Integer::sum);
                remainingSupplied.merge(supplied[slot], 1, Integer::sum);
            }
        }
        int green = remainingSupplied.entrySet().stream()
                .mapToInt(entry -> Math.min(entry.getValue(), remainingExpected.getOrDefault(entry.getKey(), 0))).sum();
        return new AlchemyFeedback(SIZE - blue - green, green, blue);
    }
}
