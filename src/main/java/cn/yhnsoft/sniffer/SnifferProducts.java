package cn.yhnsoft.sniffer;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/** Product choices: sniffer milk, vanilla dyes, and mineral items exposed by common Forge tags. */
public final class SnifferProducts {
    private static final List<Item> BASE_COLORS = List.of(
            Items.WHITE_DYE, Items.BLACK_DYE, Items.RED_DYE,
            Items.YELLOW_DYE, Items.GREEN_DYE, Items.BLUE_DYE);
    private static final List<Item> ALL_COLORS = List.of(
            Items.WHITE_DYE, Items.ORANGE_DYE, Items.MAGENTA_DYE, Items.LIGHT_BLUE_DYE,
            Items.YELLOW_DYE, Items.LIME_DYE, Items.PINK_DYE, Items.GRAY_DYE,
            Items.LIGHT_GRAY_DYE, Items.CYAN_DYE, Items.PURPLE_DYE, Items.BLUE_DYE,
            Items.BROWN_DYE, Items.GREEN_DYE, Items.RED_DYE, Items.BLACK_DYE);
    private static final List<String> MINERAL_FORMS = List.of("ingots", "gems", "raw_materials");
    private static final Map<ResourceLocation, Item> DYE_BY_ID = new HashMap<>();

    static {
        for (Item dye : ALL_COLORS) DYE_BY_ID.put(ForgeRegistries.ITEMS.getKey(dye), dye);
    }

    private SnifferProducts() {}

    public static ResourceLocation random(RandomSource random) {
        return ForgeRegistries.ITEMS.getKey(BASE_COLORS.get(random.nextInt(BASE_COLORS.size())));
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

    /** Full dye and tagged mineral pool for the test catalyst; normal egg generation stays base-color only. */
    public static ResourceLocation randomCatalystProduct(RandomSource random) {
        List<ResourceLocation> products = catalystProducts();
        return products.get(random.nextInt(products.size()));
    }

    public static List<ResourceLocation> catalystProducts() {
        Set<ResourceLocation> products = new LinkedHashSet<>();
        ALL_COLORS.forEach(dye -> products.add(BuiltInRegistries.ITEM.getKey(dye)));
        for (String form : MINERAL_FORMS) {
            BuiltInRegistries.ITEM.getTag(itemTag(form)).ifPresent(holders -> {
                for (var holder : holders) {
                    Item item = holder.value();
                    if (!isDust(BuiltInRegistries.ITEM.getKey(item), item)) {
                        products.add(normalize(BuiltInRegistries.ITEM.getKey(item)));
                    }
                }
            });
        }
        products.remove(SnifferStats.DEFAULT_PRODUCT);
        return List.copyOf(products);
    }

    public static ResourceLocation hybrid(ResourceLocation first, ResourceLocation second,
            RandomSource random, ServerLevel level) {
        first = normalize(first);
        second = normalize(second);
        Item firstDye = DYE_BY_ID.get(first);
        Item secondDye = DYE_BY_ID.get(second);
        if (firstDye == null || secondDye == null) {
            boolean firstMaterial = firstDye == null && !SnifferStats.DEFAULT_PRODUCT.equals(first);
            boolean secondMaterial = secondDye == null && !SnifferStats.DEFAULT_PRODUCT.equals(second);
            if (firstMaterial || secondMaterial) {
                if (firstDye != null) return first;
                if (secondDye != null) return second;
                return random.nextBoolean() ? first : second;
            }
            if (SnifferStats.DEFAULT_PRODUCT.equals(first) && SnifferStats.DEFAULT_PRODUCT.equals(second)) {
                return SnifferStats.DEFAULT_PRODUCT;
            }
            return random(random);
        }

        TransientCraftingContainer grid = new TransientCraftingContainer(null, 2, 1);
        grid.setItem(0, new ItemStack(firstDye));
        grid.setItem(1, new ItemStack(secondDye));
        ItemStack recipeResult = level.getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, grid, level)
                .map(recipe -> recipe.getResultItem(level.registryAccess()))
                .orElse(ItemStack.EMPTY);
        if (!recipeResult.isEmpty() && DYE_BY_ID.containsKey(ForgeRegistries.ITEMS.getKey(recipeResult.getItem()))) {
            Item result = recipeResult.getItem();
            if (random.nextFloat() >= 0.05F) return ForgeRegistries.ITEMS.getKey(result);
            return ForgeRegistries.ITEMS.getKey(ALL_COLORS.get(random.nextInt(ALL_COLORS.size())));
        }
        return random(random);
    }

    public static Component displayName(ResourceLocation id) {
        id = normalize(id);
        if (SnifferStats.DEFAULT_PRODUCT.equals(id)) {
            return Component.translatable("fluid_type.sniffercraft.sniffer_milk");
        }
        return BuiltInRegistries.ITEM.get(id).getDescription();
    }

    public static Item separationItem(ResourceLocation id) {
        return SnifferStats.DEFAULT_PRODUCT.equals(id) ? Items.AIR : BuiltInRegistries.ITEM.get(id);
    }

    public static ResourceLocation normalize(@Nullable ResourceLocation id) {
        if (id == null || SnifferStats.DEFAULT_PRODUCT.equals(id)) {
            return SnifferStats.DEFAULT_PRODUCT;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item instanceof DyeItem) return id;
        String path = id.getPath();
        boolean dust = isDust(id, item);
        boolean raw = isTagged(item, "raw_materials") || path.startsWith("raw_");
        if (dust || raw) {
            String material = materialKey(id, item);
            Item replacement = findMaterialItem(id, "ingots", material, material + "_ingot", "ingot_" + material);
            if (replacement != Items.AIR) return BuiltInRegistries.ITEM.getKey(replacement);
            if (dust) {
                replacement = findMaterialItem(id, "gems", material, material, material + "_gem", "gem_" + material);
                if (replacement == Items.AIR) {
                    replacement = findMaterialItem(id, "raw_materials", material, "raw_" + material);
                }
                return replacement == Items.AIR ? SnifferStats.DEFAULT_PRODUCT : BuiltInRegistries.ITEM.getKey(replacement);
            }
        }
        boolean validMaterial = raw || path.startsWith("ingot_") || path.endsWith("_ingot")
                || path.startsWith("gem_") || path.endsWith("_gem") || isTagged(item, "ingots") || isTagged(item, "gems");
        return item == Items.AIR || !validMaterial ? SnifferStats.DEFAULT_PRODUCT : id;
    }

    public static Component compoundMaterialName(ResourceLocation id) {
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item instanceof DyeItem dye) {
            return Component.translatable("item.sniffercraft.compound_color." + dye.getDyeColor().getName());
        }
        String name = item.getDescription().getString()
                .replaceFirst("(?i)^(?:raw\\s+|粗)", "")
                .replaceFirst("(?i)(?:\\s+(?:ingot|dust)|[锭錠粉])$", "");
        return Component.literal(name);
    }

    @Nullable
    public static Block oreBlock(ResourceLocation id) {
        if (id.equals(ResourceLocation.withDefaultNamespace("netherite_ingot"))) {
            return Blocks.ANCIENT_DEBRIS;
        }
        String material = materialKey(id, BuiltInRegistries.ITEM.get(id));
        Item ore = findMaterialItem(id, "ores", material, material + "_ore", "ore_" + material,
                "deepslate_" + material + "_ore", "deepslate_ore_" + material, "nether_" + material + "_ore");
        return ore instanceof BlockItem blockItem ? blockItem.getBlock() : null;
    }

    private static Item findMaterialItem(ResourceLocation source, String form, String material, String... paths) {
        for (String path : paths) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(source.getNamespace(), path);
            Item item = BuiltInRegistries.ITEM.get(id);
            if (item != Items.AIR && !isDust(id, item) && (!form.equals("ores") || item instanceof BlockItem)) {
                return item;
            }
        }
        return BuiltInRegistries.ITEM.getTag(itemTag(form + "/" + material))
                .stream().flatMap(holders -> holders.stream().map(Holder::value))
                .filter(item -> !isDust(BuiltInRegistries.ITEM.getKey(item), item))
                .filter(item -> !form.equals("ores") || item instanceof BlockItem)
                .min(Comparator.<Item>comparingInt(item ->
                        BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(source.getNamespace()) ? 0 : 1)
                        .thenComparing(BuiltInRegistries.ITEM::getKey))
                .orElse(Items.AIR);
    }

    private static String materialKey(ResourceLocation id, Item item) {
        return ForgeRegistries.ITEMS.getHolder(item).stream().flatMap(Holder::tags)
                .map(TagKey::location)
                .filter(tag -> tag.getNamespace().equals("forge"))
                .map(ResourceLocation::getPath)
                .filter(path -> path.startsWith("ingots/") || path.startsWith("gems/")
                        || path.startsWith("raw_materials/") || path.startsWith("dusts/"))
                .map(path -> path.substring(path.indexOf('/') + 1))
                .sorted()
                .findFirst()
                .orElseGet(() -> id.getPath().replaceFirst("^(?:raw_|ingot_|gem_|dust_)", "")
                        .replaceFirst("_(?:ingot|gem|dust)$", ""));
    }

    private static boolean isDust(ResourceLocation id, Item item) {
        return id.getPath().startsWith("dust_") || id.getPath().endsWith("_dust") || isTagged(item, "dusts");
    }

    private static boolean isTagged(Item item, String name) {
        return ForgeRegistries.ITEMS.getHolder(item).map(holder -> holder.is(itemTag(name))).orElse(false);
    }

    private static TagKey<Item> itemTag(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("forge", path));
    }
}
