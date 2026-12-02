package cn.yhnsoft.sniffercraft.sniffer;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/** Finished materials from AllTheOres 2.2.4 and the vanilla materials it processes. */
enum SnifferMaterial {
    ALUMINUM("aluminum", "alltheores", "aluminum_ingot"),
    IRIDIUM("iridium", "alltheores", "iridium_ingot"),
    LEAD("lead", "alltheores", "lead_ingot"),
    NICKEL("nickel", "alltheores", "nickel_ingot"),
    OSMIUM("osmium", "alltheores", "osmium_ingot"),
    PLATINUM("platinum", "alltheores", "platinum_ingot"),
    SILVER("silver", "alltheores", "silver_ingot"),
    TIN("tin", "alltheores", "tin_ingot"),
    URANIUM("uranium", "alltheores", "uranium_ingot"),
    ZINC("zinc", "alltheores", "zinc_ingot"),
    BRASS("brass", "alltheores", "brass_ingot"),
    BRONZE("bronze", "alltheores", "bronze_ingot"),
    CONSTANTAN("constantan", "alltheores", "constantan_ingot"),
    ELECTRUM("electrum", "alltheores", "electrum_ingot"),
    ENDERIUM("enderium", "alltheores", "enderium_ingot"),
    INVAR("invar", "alltheores", "invar_ingot"),
    LUMIUM("lumium", "alltheores", "lumium_ingot"),
    SIGNALUM("signalum", "alltheores", "signalum_ingot"),
    STEEL("steel", "alltheores", "steel_ingot"),
    PERIDOT("peridot", "alltheores", "peridot"),
    RUBY("ruby", "alltheores", "ruby"),
    SAPPHIRE("sapphire", "alltheores", "sapphire"),
    COPPER("copper", "minecraft", "copper_ingot"),
    IRON("iron", "minecraft", "iron_ingot"),
    GOLD("gold", "minecraft", "gold_ingot"),
    DIAMOND("diamond", "minecraft", "diamond"),
    NETHERITE("netherite", "minecraft", "netherite_ingot");

    private static final SnifferMaterial[] MATERIALS = values();
    private static final Map<ResourceLocation, SnifferMaterial> BY_PRODUCT = new HashMap<>();
    private static final Map<String, SnifferMaterial> BY_KEY = new HashMap<>();
    private static final Map<String, SnifferMaterial> BY_ITEM_PATH = new HashMap<>();
    private static final Set<String> LEGACY_FORMS = Set.of("ingots", "gems", "raw_materials", "dusts");

    static {
        for (SnifferMaterial material : MATERIALS) {
            BY_PRODUCT.put(material.product, material);
            BY_KEY.put(material.key, material);
            BY_ITEM_PATH.put(material.product.getPath(), material);
            BY_ITEM_PATH.put("raw_" + material.key, material);
            BY_ITEM_PATH.put(material.key + "_dust", material);
            BY_ITEM_PATH.put("dust_" + material.key, material);
            if (material.form.equals("ingots")) {
                BY_ITEM_PATH.put("ingot_" + material.key, material);
            } else {
                BY_ITEM_PATH.put("gem_" + material.key, material);
                BY_ITEM_PATH.put(material.key + "_gem", material);
            }
        }
    }

    private final String key;
    private final ResourceLocation product;
    private final String form;

    SnifferMaterial(String key, String namespace, String itemPath) {
        this.key = key;
        product = ResourceLocation.fromNamespaceAndPath(namespace, itemPath);
        form = itemPath.endsWith("_ingot") ? "ingots" : "gems";
    }

    ResourceLocation product() {
        return product;
    }

    Component displayName() {
        return Component.translatable("item.sniffercraft.compound_material." + key);
    }

    Item outputItem() {
        Item registered = BuiltInRegistries.ITEM.get(product);
        if (registered != Items.AIR) return registered;

        TagKey<Item> equivalents = TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath("forge", form + "/" + key));
        return BuiltInRegistries.ITEM.getTag(equivalents).stream()
                .flatMap(holders -> holders.stream().map(Holder::value))
                .filter(item -> item != Items.AIR)
                .min(Comparator.comparing(BuiltInRegistries.ITEM::getKey))
                .orElse(Items.AIR);
    }

    @Nullable
    static SnifferMaterial byProduct(ResourceLocation product) {
        return BY_PRODUCT.get(product);
    }

    @Nullable
    static SnifferMaterial byModelIndex(int index) {
        return index >= 1 && index <= MATERIALS.length ? MATERIALS[index - 1] : null;
    }

    @Nullable
    static SnifferMaterial fromLegacyItem(ResourceLocation id) {
        SnifferMaterial match = BY_ITEM_PATH.get(id.getPath());
        if (match != null) return match;

        return ForgeRegistries.ITEMS.getHolder(id).stream().flatMap(Holder::tags)
                .map(TagKey::location)
                .filter(tag -> tag.getNamespace().equals("forge"))
                .map(ResourceLocation::getPath)
                .sorted()
                .map(SnifferMaterial::fromLegacyTag)
                .filter(material -> material != null)
                .findFirst().orElse(null);
    }

    @Nullable
    private static SnifferMaterial fromLegacyTag(String path) {
        int slash = path.indexOf('/');
        if (slash < 0 || !LEGACY_FORMS.contains(path.substring(0, slash))) return null;
        return BY_KEY.get(path.substring(slash + 1));
    }
}
