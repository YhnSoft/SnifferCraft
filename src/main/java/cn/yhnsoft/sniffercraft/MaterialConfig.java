package cn.yhnsoft.sniffercraft;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.mojang.logging.LogUtils;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.ForgeConfigSpec;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public final class MaterialConfig {
    private static final Logger LOGGER = LogUtils.getLogger();
    static final String FILE = "sniffercraft-materials.toml";
    static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.BooleanValue BUILT_INS;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> DISABLED;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> CUSTOM;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> DIRECT_FLUIDS;
    private static final ForgeConfigSpec.ConfigValue<List<? extends UnmodifiableConfig>> ACQUISITION;
    private static final Acquisition DEFAULT_ACQUISITION = new Acquisition(null, true, true, List.of());
    private static final Settings DEFAULT = new Settings(true, Set.of(), Set.of(), Set.of(), Map.of());
    private static volatile Snapshot local;
    private static volatile Snapshot remote;
    private static volatile String recoveryWarning;

    static {
        ForgeConfigSpec.Builder builder = GameplayConfig.builder();
        builder.push("materialMilk");
        BUILT_INS = builder.comment("Enable the built-in AllTheOres and vanilla materials. Dye milk is separate.")
                .define("enableBuiltInMaterials", true);
        DISABLED = builder.comment("Canonical item IDs of individual built-in materials to disable.",
                        "Example: [\"alltheores:ruby\", \"minecraft:diamond\"]")
                .defineListAllowEmpty("disabledBuiltInMaterials", List.<String>of(), MaterialConfig::validId);
        CUSTOM = builder.comment("Item IDs to use as custom milk products. An explicit entry overrides the built-in settings.",
                        "Example: [\"minecraft:amethyst_shard\", \"minecraft:echo_shard\"]",
                        "IDs for items that are not installed are ignored.")
                .defineListAllowEmpty("customMaterials", List.<String>of(), MaterialConfig::validId);
        DIRECT_FLUIDS = builder.comment("Registered fluid IDs to produce directly. Each fluid needs a bucket item.")
                .defineListAllowEmpty("directFluids", List.<String>of(), MaterialConfig::validId);
        ACQUISITION = builder.comment(
                        "Per-product ways to obtain milk, using inline tables with an item ID.",
                        "Optional keys: archaeology, alchemy, breeding, hybridRecipes.",
                        "Hybrid recipes list pairs of product IDs separated by a comma. Parent order does not matter.",
                        "Example: [{ item = \"minecraft:diamond\", archaeology = false, alchemy = true, breeding = true, hybridRecipes = [\"minecraft:red_dye,minecraft:blue_dye\"] }]")
                .defineListAllowEmpty("acquisition", List.<UnmodifiableConfig>of(), MaterialConfig::validAcquisition);
        builder.pop();
        SPEC = builder.build();
    }

    private MaterialConfig() {}

    public record ParentPair(ResourceLocation first, ResourceLocation second) {}

    public record Acquisition(@Nullable Boolean archaeology, boolean alchemy, boolean breeding,
                              List<ParentPair> hybridRecipes) {}

    public record Settings(boolean enableBuiltInMaterials, Set<ResourceLocation> disabledBuiltInMaterials,
                           Set<ResourceLocation> customMaterials, Set<ResourceLocation> directFluids,
                           Map<ResourceLocation, Acquisition> acquisition) {
        public boolean enablesBuiltIn(ResourceLocation item) {
            return enableBuiltInMaterials && !disabledBuiltInMaterials.contains(item);
        }

        public Acquisition acquisitionOf(ResourceLocation product) {
            return acquisition.getOrDefault(product, DEFAULT_ACQUISITION);
        }
    }

    public static Settings settings() {
        Snapshot snapshot = active();
        return snapshot == null ? DEFAULT : snapshot.materials();
    }

    @Nullable
    static UnmodifiableConfig values() {
        Snapshot snapshot = active();
        return snapshot == null ? null : snapshot.values();
    }

    @Nullable
    private static Snapshot active() {
        Snapshot synced = remote;
        return synced == null ? local : synced;
    }

    static void load(Path directory) {
        GameplayConfigFile.Loaded loaded = GameplayConfigFile.load(directory.resolve(FILE), SPEC);
        local = snapshot(loaded.values());
        recoveryWarning = loaded.warning();
    }

    public static void warnOnLogin(ServerPlayer player) {
        String warning = recoveryWarning;
        if (warning != null && (player.hasPermissions(2) || player.server.isSingleplayerOwner(player.getGameProfile()))) {
            player.sendSystemMessage(Component.translatable("message.sniffercraft.config.recovery", warning));
        }
    }

    static byte[] encodeLocal() {
        Snapshot snapshot = local;
        return snapshot == null ? RecipeDefaults.bytes() : snapshot.encoded();
    }

    static void acceptRemote(byte[] bytes) {
        try {
            CommentedConfig values = GameplayConfigFile.parse(bytes);
            SPEC.correct(values);
            remote = snapshot(values);
        } catch (RuntimeException | CharacterCodingException error) {
            LOGGER.warn("Could not read SnifferCraft server configuration. Using defaults: {}", error.toString());
            remote = snapshot(GameplayConfigFile.defaults(SPEC));
        }
    }

    static void clearRemote() {
        remote = null;
    }

    private static Snapshot snapshot(CommentedConfig values) {
        return new Snapshot(values.unmodifiable(), readSettings(values), GameplayConfigFile.encode(values));
    }

    private record Snapshot(UnmodifiableConfig values, Settings materials, byte[] encoded) {}

    private static Settings readSettings(UnmodifiableConfig values) {
        return new Settings(values.getOrElse(BUILT_INS.getPath(), BUILT_INS.getDefault()),
                ids(values.getOrElse(DISABLED.getPath(), DISABLED.getDefault())),
                ids(values.getOrElse(CUSTOM.getPath(), CUSTOM.getDefault())),
                ids(values.getOrElse(DIRECT_FLUIDS.getPath(), DIRECT_FLUIDS.getDefault())),
                acquisitionRules(values.getOrElse(ACQUISITION.getPath(), ACQUISITION.getDefault())));
    }

    private static boolean validId(Object value) {
        if (!(value instanceof String name)) return false;
        ResourceLocation id = ResourceLocation.tryParse(name);
        return id != null && !id.getPath().isEmpty();
    }

    private static boolean validAcquisition(Object value) {
        if (!(value instanceof UnmodifiableConfig rule) || !validId(rule.getRaw("item"))) return false;
        Object recipes = rule.getRaw("hybridRecipes");
        return optionalBoolean(rule.getRaw("archaeology")) && optionalBoolean(rule.getRaw("alchemy"))
                && optionalBoolean(rule.getRaw("breeding"))
                && (recipes == null || recipes instanceof List<?> list && list.stream().allMatch(MaterialConfig::validPair));
    }

    private static boolean optionalBoolean(@Nullable Object value) {
        return value == null || value instanceof Boolean;
    }

    private static boolean validPair(Object value) {
        if (!(value instanceof String recipe)) return false;
        String[] parents = recipe.split(",", -1);
        return parents.length == 2 && validId(parents[0].trim()) && validId(parents[1].trim());
    }

    private static Map<ResourceLocation, Acquisition> acquisitionRules(List<? extends UnmodifiableConfig> configured) {
        Map<ResourceLocation, Acquisition> rules = new LinkedHashMap<>();
        for (UnmodifiableConfig rule : configured) {
            if (!validAcquisition(rule)) continue;
            ResourceLocation product = ResourceLocation.tryParse(rule.get("item"));
            List<String> recipes = rule.getOrElse("hybridRecipes", List.<String>of());
            List<ParentPair> pairs = recipes.stream().map(recipe -> {
                String[] parents = recipe.split(",", -1);
                return new ParentPair(ResourceLocation.tryParse(parents[0].trim()),
                        ResourceLocation.tryParse(parents[1].trim()));
            }).toList();
            rules.put(product, new Acquisition(rule.get("archaeology"), rule.getOrElse("alchemy", true),
                    rule.getOrElse("breeding", true), pairs));
        }
        return Collections.unmodifiableMap(rules);
    }

    private static Set<ResourceLocation> ids(List<? extends String> names) {
        Set<ResourceLocation> ids = new LinkedHashSet<>();
        for (String name : names) {
            ResourceLocation id = ResourceLocation.tryParse(name);
            if (id != null && !id.getPath().isEmpty()) ids.add(id);
        }
        return Collections.unmodifiableSet(ids);
    }
}
