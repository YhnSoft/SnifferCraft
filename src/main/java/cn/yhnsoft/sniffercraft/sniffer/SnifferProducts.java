package cn.yhnsoft.sniffercraft.sniffer;

import cn.yhnsoft.sniffercraft.GameplayConfig;
import cn.yhnsoft.sniffercraft.MaterialConfig;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/** Product choices: sniffer milk, vanilla dyes, and the fixed AllTheOres material list. */
public final class SnifferProducts {
    private static final int FLUID_CODE_FLAG = 1 << 30;
    private static final List<Item> ALL_COLORS = List.of(
            Items.WHITE_DYE, Items.ORANGE_DYE, Items.MAGENTA_DYE, Items.LIGHT_BLUE_DYE,
            Items.YELLOW_DYE, Items.LIME_DYE, Items.PINK_DYE, Items.GRAY_DYE,
            Items.LIGHT_GRAY_DYE, Items.CYAN_DYE, Items.PURPLE_DYE, Items.BLUE_DYE,
            Items.BROWN_DYE, Items.GREEN_DYE, Items.RED_DYE, Items.BLACK_DYE);
    private static final Map<ResourceLocation, Item> DYE_BY_ID = new HashMap<>();

    static {
        for (Item dye : ALL_COLORS) DYE_BY_ID.put(ForgeRegistries.ITEMS.getKey(dye), dye);
    }

    private SnifferProducts() {}

    private static List<ResourceLocation> baseEggProducts(Predicate<ResourceLocation> allowed) {
        return GameplayConfig.EGG_PRODUCTS.get().stream()
                .map(ResourceLocation::tryParse)
                .map(SnifferProducts::availableProduct)
                .filter(product -> product != null && allowed.test(product))
                .toList();
    }

    public static ResourceLocation randomArchaeologyProduct(RandomSource random) {
        MaterialConfig.Settings settings = MaterialConfig.settings();
        Set<ResourceLocation> products = new LinkedHashSet<>(baseEggProducts(
                product -> !Boolean.FALSE.equals(settings.acquisitionOf(product).archaeology())));
        settings.acquisition().forEach((product, rule) -> {
            if (Boolean.TRUE.equals(rule.archaeology()) && product.equals(availableProduct(product))) {
                products.add(product);
            }
        });
        return randomProduct(List.copyOf(products), random);
    }

    private static ResourceLocation randomProduct(List<ResourceLocation> products, RandomSource random) {
        return products.isEmpty() ? SnifferStats.DEFAULT_PRODUCT : products.get(random.nextInt(products.size()));
    }

    public static int dyeCount() {
        return ALL_COLORS.size();
    }

    public static int dyeIndex(ResourceLocation product) {
        return ALL_COLORS.indexOf(BuiltInRegistries.ITEM.get(product));
    }

    public static ResourceLocation dyeProduct(int index) {
        return BuiltInRegistries.ITEM.getKey(ALL_COLORS.get(index));
    }

    public static List<ResourceLocation> activeDyes() {
        return ALL_COLORS.stream().map(BuiltInRegistries.ITEM::getKey).filter(SnifferProducts::isEnabledDye).toList();
    }

    private static boolean isEnabledDye(ResourceLocation product) {
        return !GameplayConfig.DISABLED_DYES.get().contains(product.toString());
    }

    /** Normal egg generation uses the base dyes; catalysts also use the configured materials. */
    public static ResourceLocation randomCatalystProduct(RandomSource random) {
        return randomProduct(catalystProducts(), random);
    }

    public static List<ResourceLocation> catalystProducts() {
        Set<ResourceLocation> products = new LinkedHashSet<>(activeDyes());
        MaterialConfig.Settings settings = MaterialConfig.settings();
        for (SnifferMaterial material : SnifferMaterial.values()) {
            ResourceLocation product = resolveBuiltIn(material, settings);
            if (product != null) products.add(product);
        }
        for (ResourceLocation id : settings.customMaterials()) {
            if (BuiltInRegistries.ITEM.get(id) != Items.AIR && (!DYE_BY_ID.containsKey(id) || isEnabledDye(id))) {
                products.add(id);
            }
        }
        for (ResourceLocation id : settings.directFluids()) {
            if (directFluid(id) != null) products.add(id);
        }
        return List.copyOf(products);
    }

    @Nullable
    private static ResourceLocation resolveBuiltIn(@Nullable SnifferMaterial material, MaterialConfig.Settings settings) {
        if (material == null) return null;
        ResourceLocation canonical = material.product();
        if (customItem(canonical, settings) != Items.AIR) return canonical;
        if (!settings.enablesBuiltIn(canonical)) return null;

        Item output = material.outputItem();
        if (output == Items.AIR) return null;
        ResourceLocation outputId = BuiltInRegistries.ITEM.getKey(output);
        return settings.customMaterials().contains(outputId) ? outputId : canonical;
    }

    public static boolean isCustomProduct(ResourceLocation product) {
        return directFluid(product) != null || customItem(product, MaterialConfig.settings()) != Items.AIR;
    }

    @Nullable
    public static Fluid directFluid(@Nullable ResourceLocation id) {
        if (id == null || SnifferStats.DEFAULT_PRODUCT.equals(id)
                || !MaterialConfig.settings().directFluids().contains(id)) return null;
        Fluid fluid = BuiltInRegistries.FLUID.get(id);
        return fluid != Fluids.EMPTY && fluid.getBucket() != Items.AIR ? fluid : null;
    }

    @Nullable
    public static ResourceLocation directFluidProduct(Item item) {
        if (!(item instanceof BucketItem bucket)) return null;
        ResourceLocation id = BuiltInRegistries.FLUID.getKey(bucket.getFluid());
        return directFluid(id) == null ? null : id;
    }

    public static Item catalystItem(ResourceLocation product) {
        Fluid fluid = directFluid(product);
        return fluid == null ? separationItem(product) : fluid.getBucket();
    }

    private static Item customItem(ResourceLocation product, MaterialConfig.Settings settings) {
        return settings.customMaterials().contains(product) ? BuiltInRegistries.ITEM.get(product) : Items.AIR;
    }

    public static int materialModelIndex(ResourceLocation product) {
        MaterialConfig.Settings settings = MaterialConfig.settings();
        if (customItem(product, settings) != Items.AIR) return 0;
        SnifferMaterial material = SnifferMaterial.byProduct(product);
        return material != null && product.equals(resolveBuiltIn(material, settings)) ? material.ordinal() + 1 : 0;
    }

    public static int productCode(ResourceLocation product) {
        product = normalize(product);
        Fluid fluid = directFluid(product);
        if (fluid != null) return FLUID_CODE_FLAG | BuiltInRegistries.FLUID.getId(fluid);
        int dye = dyeIndex(product);
        if (dye >= 0) return dye + 1;
        Item custom = customItem(product, MaterialConfig.settings());
        // Negative values carry the synced registry ID of a configured item.
        if (custom != Items.AIR) return ~BuiltInRegistries.ITEM.getId(custom);
        int material = materialModelIndex(product);
        return material == 0 ? 0 : dyeCount() + material;
    }

    public static ResourceLocation productFromCode(int code) {
        if (code < 0) {
            Item item = BuiltInRegistries.ITEM.byId(~code);
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            return isCustomProduct(id) ? id : SnifferStats.DEFAULT_PRODUCT;
        }
        if ((code & FLUID_CODE_FLAG) != 0) {
            Fluid fluid = BuiltInRegistries.FLUID.byId(code & ~FLUID_CODE_FLAG);
            return fluid == null ? SnifferStats.DEFAULT_PRODUCT
                    : normalize(BuiltInRegistries.FLUID.getKey(fluid));
        }
        if (code == 0) return SnifferStats.DEFAULT_PRODUCT;
        if (code <= dyeCount()) return normalize(dyeProduct(code - 1));
        SnifferMaterial material = SnifferMaterial.byModelIndex(code - dyeCount());
        ResourceLocation available = resolveBuiltIn(material, MaterialConfig.settings());
        return available == null ? SnifferStats.DEFAULT_PRODUCT : available;
    }

    public static ResourceLocation hybrid(ResourceLocation first, ResourceLocation second,
            RandomSource random, ServerLevel level) {
        first = normalize(first);
        second = normalize(second);
        List<ResourceLocation> fixed = fixedCrossProducts(first, second);
        if (!fixed.isEmpty()) return randomProduct(fixed, random);
        Item firstDye = DYE_BY_ID.get(first);
        Item secondDye = DYE_BY_ID.get(second);
        if (firstDye == null || secondDye == null) {
            return fallbackProduct(fallbackRule(first, second), first, second, random);
        }

        if (!GameplayConfig.DYE_MIXING.get()) return inheritParent(first, second, random);
        List<ResourceLocation> mixtures = dyeMixProducts(first, second);
        ResourceLocation mixed = mixtures.isEmpty() ? null
                : mixtures.size() == 1 ? mixtures.get(0) : randomProduct(mixtures, random);
        if (mixed == null && GameplayConfig.USE_CRAFTING_DYE_RECIPES.get()) {
            mixed = craftingDyeResult(firstDye, secondDye, level);
        }
        if (mixed == null) {
            return fallbackProduct(GameplayConfig.DYE_MIX_FALLBACK.get(), first, second, random);
        }
        if (random.nextFloat() >= GameplayConfig.DYE_MUTATION.get()) return mixed;
        List<ResourceLocation> mutations = GameplayConfig.DYE_MUTATION_PRODUCTS.get().stream()
                .map(ResourceLocation::tryParse).map(SnifferProducts::availableProduct).filter(Objects::nonNull)
                .filter(SnifferProducts::canInheritNaturally).toList();
        return mutations.isEmpty() ? mixed : randomProduct(mutations, random);
    }

    private static String category(ResourceLocation product) {
        if (SnifferStats.DEFAULT_PRODUCT.equals(product)) return "plain";
        return DYE_BY_ID.containsKey(product) ? "dye" : "material";
    }

    private static String fallbackRule(ResourceLocation first, ResourceLocation second) {
        String a = category(first);
        String b = category(second);
        String pair = a + "+" + b;
        String reverse = b + "+" + a;
        for (String entry : GameplayConfig.HYBRID_FALLBACKS.get()) {
            String[] fields = entry.split("=", 2);
            if (fields.length == 2 && (fields[0].trim().equals(pair) || fields[0].trim().equals(reverse))) {
                return fields[1].trim();
            }
        }
        return SnifferStats.DEFAULT_PRODUCT.toString();
    }

    private static ResourceLocation fallbackProduct(String rule, ResourceLocation first, ResourceLocation second,
                                                     RandomSource random) {
        return switch (rule) {
            case "pool" -> randomProduct(baseEggProducts(SnifferProducts::canInheritNaturally), random);
            case "inherit" -> inheritParent(first, second, random);
            case "prefer_dye" -> {
                if (GameplayConfig.PREFER_DYE.get()) {
                    if (DYE_BY_ID.containsKey(first) && canInheritNaturally(first)) yield first;
                    if (DYE_BY_ID.containsKey(second) && canInheritNaturally(second)) yield second;
                }
                yield inheritParent(first, second, random);
            }
            default -> {
                ResourceLocation result = availableProduct(ResourceLocation.tryParse(rule));
                yield result != null && canInheritNaturally(result) ? result : SnifferStats.DEFAULT_PRODUCT;
            }
        };
    }

    private static List<ResourceLocation> dyeMixProducts(ResourceLocation first, ResourceLocation second) {
        Set<ResourceLocation> products = new LinkedHashSet<>();
        for (String row : GameplayConfig.DYE_MIX_RECIPES.get()) {
            String[] fields = row.split("=", 2);
            if (fields.length != 2) continue;
            String[] parents = fields[0].split(",", -1);
            if (parents.length != 2) continue;
            ResourceLocation a = ResourceLocation.tryParse(parents[0].trim());
            ResourceLocation b = ResourceLocation.tryParse(parents[1].trim());
            if (!sameParents(first, second, a, b)) continue;
            ResourceLocation result = availableProduct(ResourceLocation.tryParse(fields[1].trim()));
            if (result != null && canInheritNaturally(result)) products.add(result);
        }
        return List.copyOf(products);
    }

    @Nullable
    private static ResourceLocation craftingDyeResult(Item firstDye, Item secondDye, ServerLevel level) {
        TransientCraftingContainer grid = new TransientCraftingContainer(null, 2, 1);
        grid.setItem(0, new ItemStack(firstDye));
        grid.setItem(1, new ItemStack(secondDye));
        ItemStack recipeResult = level.getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, grid, level)
                .map(recipe -> recipe.getResultItem(level.registryAccess()))
                .orElse(ItemStack.EMPTY);
        if (!recipeResult.isEmpty()) {
            ResourceLocation result = ForgeRegistries.ITEMS.getKey(recipeResult.getItem());
            if (DYE_BY_ID.containsKey(result) && isEnabledDye(result) && canInheritNaturally(result)) return result;
        }
        return null;
    }

    private static ResourceLocation inheritParent(ResourceLocation first, ResourceLocation second, RandomSource random) {
        if (!canInheritNaturally(first)) return canInheritNaturally(second) ? second : SnifferStats.DEFAULT_PRODUCT;
        if (!canInheritNaturally(second)) return first;
        return random.nextBoolean() ? first : second;
    }

    private static boolean canInheritNaturally(ResourceLocation product) {
        MaterialConfig.Acquisition rule = MaterialConfig.settings().acquisitionOf(product);
        return rule.breeding() && rule.hybridRecipes().isEmpty();
    }

    private static List<ResourceLocation> fixedCrossProducts(ResourceLocation first, ResourceLocation second) {
        Set<ResourceLocation> products = new LinkedHashSet<>();
        MaterialConfig.settings().acquisition().forEach((product, rule) -> {
            if (rule.breeding() && product.equals(availableProduct(product))
                    && rule.hybridRecipes().stream().anyMatch(pair -> matches(pair, first, second))) {
                products.add(product);
            }
        });
        return List.copyOf(products);
    }

    private static boolean matches(MaterialConfig.ParentPair pair, ResourceLocation first, ResourceLocation second) {
        ResourceLocation a = availableProduct(pair.first());
        ResourceLocation b = availableProduct(pair.second());
        return sameParents(first, second, a, b);
    }

    private static boolean sameParents(ResourceLocation first, ResourceLocation second,
                                       @Nullable ResourceLocation a, @Nullable ResourceLocation b) {
        return first.equals(a) && second.equals(b) || first.equals(b) && second.equals(a);
    }

    public static boolean canAlchemyProduce(ResourceLocation product) {
        if (SnifferStats.DEFAULT_PRODUCT.equals(product)) {
            return false;
        }
        return MaterialConfig.settings().acquisitionOf(product).alchemy();
    }

    public static Component displayName(ResourceLocation id) {
        id = normalize(id);
        if (SnifferStats.DEFAULT_PRODUCT.equals(id)) {
            return Component.translatable("fluid_type.sniffercraft.sniffer_milk");
        }
        Fluid fluid = directFluid(id);
        if (fluid != null) return fluid.getFluidType().getDescription();
        SnifferMaterial material = SnifferMaterial.byProduct(id);
        return material == null ? BuiltInRegistries.ITEM.get(id).getDescription() : material.displayName();
    }

    public static Item separationItem(ResourceLocation id) {
        Item dye = DYE_BY_ID.get(id);
        if (dye != null) return isEnabledDye(id) ? dye : Items.AIR;

        MaterialConfig.Settings settings = MaterialConfig.settings();
        Item custom = customItem(id, settings);
        if (custom != Items.AIR) return custom;

        SnifferMaterial material = SnifferMaterial.byProduct(id);
        return material != null && settings.enablesBuiltIn(id) ? material.outputItem() : Items.AIR;
    }

    public static ResourceLocation normalize(@Nullable ResourceLocation id) {
        ResourceLocation available = availableProduct(id);
        return available == null ? SnifferStats.DEFAULT_PRODUCT : available;
    }

    /** A material has an alchemy target only if a finished item exists for it in this pack. */
    @Nullable
    public static ResourceLocation availableProduct(@Nullable ResourceLocation id) {
        if (id == null) return null;
        if (SnifferStats.DEFAULT_PRODUCT.equals(id)) return id;
        if (DYE_BY_ID.containsKey(id)) return isEnabledDye(id) ? id : null;

        MaterialConfig.Settings settings = MaterialConfig.settings();
        if (customItem(id, settings) != Items.AIR) return id;
        if (directFluid(id) != null) return id;
        ResourceLocation fluidId = directFluidProduct(BuiltInRegistries.ITEM.get(id));
        if (fluidId != null) return fluidId;
        SnifferMaterial material = SnifferMaterial.byProduct(id);
        if (material == null) material = SnifferMaterial.fromLegacyItem(id);
        return resolveBuiltIn(material, settings);
    }

    public static Component compoundMaterialName(ResourceLocation id) {
        Fluid fluid = directFluid(id);
        if (fluid != null) return fluid.getFluidType().getDescription();
        SnifferMaterial material = SnifferMaterial.byProduct(id);
        if (material != null) return material.displayName();
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item instanceof DyeItem dye) {
            return Component.translatable("item.sniffercraft.compound_color." + dye.getDyeColor().getName());
        }
        return item.getDescription();
    }
}
