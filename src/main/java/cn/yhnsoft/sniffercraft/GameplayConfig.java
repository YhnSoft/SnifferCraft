package cn.yhnsoft.sniffercraft;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;

public final class GameplayConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final Supplier<Boolean> TRAITS_ENABLED = flag("traits.enabled",
            true, "Enable trait effects and inheritance.");
    public static final Supplier<Boolean> ARCHAEOLOGY_ENABLED = flag("traits.randomizeArchaeologyEggs",
            true, "Assign randomized traits to eggs found through archaeology.");
    public static final Supplier<Integer> TRAIT_MIN = integer("traits.minimum",
            1, 1, 10000, "Minimum stored trait value.");
    public static final Supplier<Integer> TRAIT_MAX = integer("traits.maximum",
            100, 1, 10000, "Maximum stored trait value.");
    public static final Supplier<Integer> TRAIT_DEFAULT = integer("traits.defaultValue",
            1, 1, 10000, "Trait value for eggs without inherited data.");
    public static final Supplier<Integer> EGG_MIN = integer("traits.archaeologyMin",
            1, 1, 10000, "Minimum randomized archaeology egg trait.");
    public static final Supplier<Integer> EGG_MAX = integer("traits.archaeologyMax",
            3, 1, 10000, "Maximum randomized archaeology egg trait.");
    public static final Supplier<Integer> BREED_MIN = integer("traits.breedingMinShift",
            RecipeDefaults.get("traits.breedingMinShift"), -10000, 10000,
            "Minimum random trait change when neither parent was fed salad.");
    public static final Supplier<Integer> BREED_MAX = integer("traits.breedingMaxShift",
            RecipeDefaults.get("traits.breedingMaxShift"), -10000, 10000,
            "Maximum random trait change when neither parent was fed salad.");
    public static final Supplier<Boolean> SALAD_ENABLED = flag("traits.enableSaladFeeding",
            RecipeDefaults.get("traits.enableSaladFeeding"), "Allow torchflower salad to ready sniffers for breeding and boost inheritance.");
    public static final Supplier<Integer> SALAD_MIN = integer("traits.oneSaladMinShift",
            RecipeDefaults.get("traits.oneSaladMinShift"), -10000, 10000,
            "Minimum random trait change if exactly one parent was fed salad.");
    public static final Supplier<Integer> SALAD_MAX = integer("traits.oneSaladMaxShift",
            RecipeDefaults.get("traits.oneSaladMaxShift"), -10000, 10000,
            "Maximum random trait change if exactly one parent was fed salad.");
    public static final Supplier<Integer> SALAD_DOUBLE = integer("traits.twoSaladsShift",
            RecipeDefaults.get("traits.twoSaladsShift"), -10000, 10000,
            "Fixed trait change applied to every offspring trait if both parents were fed salad.");
    public static final Supplier<Integer> SALAD_NUTRITION = integer("traits.saladNutrition",
            6, 0, 20, "Player hunger points restored by salad.");
    public static final Supplier<Double> SALAD_SATURATION = decimal("traits.saladSaturation",
            0.6, 0, 10, "Player saturation modifier for salad.");
    public static final Supplier<Integer> EGGS_BASE = integer("traits.baseEggsPerBreeding",
            1, 1, 64, "Number of eggs laid before the yield bonus.");
    public static final Supplier<Integer> EGGS_STEP = integer("traits.yieldPerExtraEgg",
            10, 0, 10000, "Yield points per extra egg. Zero disables the bonus.");
    public static final Supplier<Integer> EGGS_LIMIT = integer("traits.maxEggsPerBreeding",
            64, 1, 64, "Safety limit on eggs laid per breeding.");
    public static final Supplier<Integer> BABY_TICKS = integer("traits.baseBabyTicks",
            24000, 1, 1000000, "Base juvenile duration, in ticks.");
    public static final Supplier<Integer> BREED_TICKS = integer("traits.baseBreedingCooldownTicks",
            6000, 1, 1000000, "Base breeding cooldown, in ticks.");
    public static final Supplier<Integer> GROWTH_MIN = integer("traits.minGrowthTicks",
            100, 1, 1000000, "Shortest growth and breeding duration, in ticks.");
    public static final Supplier<Integer> PRODUCTION_SCALE = integer("traits.productionExtraPerPoint",
            1, 0, 1000, "Extra digging cooldown ticks removed per trait point above one.");
    public static final Supplier<Boolean> DYE_MIXING = flag("traits.enableDyeMixing",
            RecipeDefaults.get("traits.enableDyeMixing"), "Apply the configured mix table when both parents produce dyes.");
    public static final Supplier<List<? extends String>> DYE_MIX_RECIPES = recipeStrings("traits.dyeMixRecipes",
            "Dye mixtures as parent_a,parent_b=child. Parent order does not matter.", entry -> formula(entry, 2, 1));
    public static final Supplier<Boolean> USE_CRAFTING_DYE_RECIPES = flag("traits.useCraftingDyeRecipes",
            RecipeDefaults.get("traits.useCraftingDyeRecipes"), "Consult crafting recipes for dye pairs without a configured mix.");
    public static final Supplier<String> DYE_MIX_FALLBACK = string("traits.dyeMixFallback",
            RecipeDefaults.get("traits.dyeMixFallback"), "Fallback for unmatched dye mixes: pool, inherit, or a product ID.");
    public static final Supplier<List<? extends String>> HYBRID_FALLBACKS = recipeStrings("traits.hybridFallbacks",
            "Fallback rules as category_a+category_b=pool, inherit, prefer_dye, or a product ID.");
    public static final Supplier<List<? extends String>> DYE_MUTATION_PRODUCTS = recipeStrings("traits.dyeMutationProducts",
            "Eligible products when a dye mix mutates.", GameplayConfig::productId);
    public static final Supplier<Double> DYE_MUTATION = decimal("traits.dyeMutationChance",
            RecipeDefaults.get("traits.dyeMutationChance"), 0, 1, "Chance of a random dye after a valid dye mix.");
    public static final Supplier<Boolean> PREFER_DYE = flag("traits.preferDyeInMaterialCrosses",
            RecipeDefaults.get("traits.preferDyeInMaterialCrosses"),
            "Apply the prefer_dye rule when configured. Otherwise randomly inherit either parent.");
    public static final Supplier<List<? extends String>> EGG_PRODUCTS = recipeStrings("traits.baseEggProducts",
            "Possible product IDs for archaeology eggs and fallback crosses.", GameplayConfig::productId);

    public static final Supplier<Boolean> MILKING = flag("milk.enableMilking",
            true, "Allow milking sniffers with an empty bucket.");
    public static final Supplier<Boolean> MILK_BABIES = flag("milk.milkJuveniles",
            false, "Allow milking juvenile sniffers.");
    public static final Supplier<List<? extends String>> DISABLED_DYES = strings("milk.disabledDyeProducts",
            List.of(), "Dye item IDs to exclude from milk products, catalysts and alchemy.");
    public static final Supplier<Boolean> ENABLE_FEED = flag("milk.enableMaterialFeeding",
            true, "Allow feeding material milk to sniffers.");
    public static final Supplier<Double> FEED_CHANCE = decimal("milk.conversionChance",
            0.05, 0, 1, "Chance that material milk changes a sniffer product.");
    public static final Supplier<Integer> FEED_LIMIT = integer("milk.maxConsecutiveFailures",
            5, 0, 10000, "Consecutive failures before refusal. Zero means unlimited.");
    public static final Supplier<Boolean> FEED_CONSUME = flag("milk.consumeMilkWhenFeeding",
            true, "Consume a bucket of material milk per feeding in survival.");
    public static final Supplier<Boolean> CATALYSTS = flag("milk.enableCatalysts",
            true, "Enable the creative mutation catalyst variants and their interaction.");
    public static final Supplier<Integer> DRINK_TICKS = integer("milk.drinkTicks",
            32, 1, 32767, "Time to drink milk, in ticks.");
    public static final Supplier<Boolean> DRINK_PLAIN = flag("milk.allowPlainMilkDrinking",
            true, "Allow drinking ordinary sniffer milk.");
    public static final Supplier<Boolean> DRINK_DYE = flag("milk.allowDyeMilkDrinking",
            true, "Allow drinking dye milk.");
    public static final Supplier<Boolean> DRINK_MATERIAL = flag("milk.allowMaterialMilkDrinking",
            false, "Allow drinking material milk.");
    public static final Supplier<Boolean> DRINK_STRANGE = flag("milk.allowStrangeMilkDrinking",
            true, "Allow drinking strange milk.");
    public static final Supplier<List<? extends String>> PLAIN_EFFECTS = strings("milk.plainMilkEffects",
            List.of("minecraft:regeneration,120,0", "minecraft:resistance,200,0"), "Effects as effect_id,ticks,amplifier, with zero-based amplifiers.");
    public static final Supplier<List<? extends String>> DYE_EFFECTS = strings("milk.dyeMilkEffects",
            List.of("minecraft:regeneration,120,0", "minecraft:resistance,200,0"), "Effects as effect_id,ticks,amplifier.");
    public static final Supplier<List<? extends String>> MATERIAL_EFFECTS = strings("milk.materialMilkEffects",
            List.of(), "Effects as effect_id,ticks,amplifier, if material milk is drinkable.");
    public static final Supplier<List<? extends String>> STRANGE_EFFECTS = strings("milk.strangeMilkEffects",
            List.of("minecraft:wither,200,0"), "Effects as effect_id,ticks,amplifier.");

    public static final Supplier<Boolean> INCUBATOR_ENABLED = flag("incubator.enabled",
            true, "Enable powered incubation.");
    public static final Supplier<Integer> INCUBATOR_CAPACITY = integer("incubator.energyCapacity",
            32000, 1, 32767, "Energy buffer in FE.");
    public static final Supplier<Integer> INCUBATOR_RECEIVE = integer("incubator.maxReceivePerTransfer",
            32768, 0, 1000000, "Maximum accepted FE per energy transfer.");
    public static final Supplier<Integer> INCUBATOR_SPEED = integer("incubator.baseSpeed",
            4, 1, 32, "Hatch speed multiplier with no cards.");
    public static final Supplier<Integer> INCUBATOR_POWER = integer("incubator.basePower",
            16, 0, 32767, "FE per accelerated tick with no cards. Zero is free.");
    public static final Supplier<Integer> CARD_LIMIT = integer("incubator.maxActiveCards",
            3, 0, 3, "Number of effective cards in the three upgrade slots.");
    public static final Supplier<Integer> CARD_SPEED = integer("incubator.speedPerCard",
            2, 1, 8, "Multiplier to hatch speed per active card.");
    public static final Supplier<Integer> CARD_POWER = integer("incubator.powerPerCard",
            4, 1, 8, "Multiplier to energy draw per active card.");

    public static final Supplier<Boolean> SEPARATOR_ENABLED = flag("separator.enabled",
            true, "Enable separation and its input ports.");
    public static final Supplier<Integer> SEPARATOR_TANK = integer("separator.tankCapacity",
            8000, 1000, 32767, "Input and output tank capacity in mB.");
    public static final Supplier<Integer> SEPARATOR_ENERGY = integer("separator.energyCapacity",
            32000, 1, 32767, "Energy buffer in FE.");
    public static final Supplier<Integer> SEPARATOR_RECEIVE = integer("separator.maxReceivePerTransfer",
            32000, 0, 1000000, "Maximum accepted FE per energy transfer.");
    public static final Supplier<Integer> SEPARATOR_POWER = integer("separator.powerPerTick",
            RecipeDefaults.get("separator.powerPerTick"), 0, 32767, "Default FE per processing tick.");
    public static final Supplier<Integer> SEPARATOR_TIME = integer("separator.processTicks",
            RecipeDefaults.get("separator.processTicks"), 1, 32767, "Default processing time per operation, in ticks.");
    public static final Supplier<Integer> SEPARATOR_INPUT = integer("separator.inputMb",
            RecipeDefaults.get("separator.inputMb"), 1, 32767, "Default compound consumed per operation, in mB.");
    public static final Supplier<Integer> SEPARATOR_OUTPUT = integer("separator.outputMb",
            RecipeDefaults.get("separator.outputMb"), 0, 32767, "Default milk produced per operation, in mB.");
    public static final Supplier<Integer> SEPARATOR_SOLID = integer("separator.solidCount",
            RecipeDefaults.get("separator.solidCount"), 0, 64, "Default material item count per operation.");
    public static final Supplier<List<? extends UnmodifiableConfig>> SEPARATION_RECIPES = recipeTables("separator.recipes",
            "Each row matches an input product ID or @compounds. An exact match takes priority.",
            GameplayConfig::separationEntry);

    public static final Supplier<Boolean> ALCHEMY_ENABLED = flag("alchemy.enabled",
            true, "Enable the alchemy table.");
    public static final Supplier<Boolean> ALCHEMY_BUTTON = flag("alchemy.enableButton",
            true, "Allow crafting from the GUI button.");
    public static final Supplier<Boolean> ALCHEMY_REDSTONE = flag("alchemy.enableRedstone",
            true, "Allow crafting on a rising redstone signal.");
    public static final Supplier<Integer> ALCHEMY_TANK = integer("alchemy.tankCapacity",
            8000, 1000, 32767, "Capacity of each alchemy tank in mB.");
    public static final Supplier<Integer> ALCHEMY_INPUT = integer("alchemy.inputMbPerTank",
            RecipeDefaults.get("alchemy.inputMbPerTank"), 1, 32767, "Amount consumed from each of the four tanks per attempt.");
    public static final Supplier<Integer> ALCHEMY_OUTPUT = integer("alchemy.outputMb",
            RecipeDefaults.get("alchemy.outputMb"), 1, 32767, "Amount of result fluid produced per attempt.");
    public static final Supplier<Boolean> ALCHEMY_CONSUME_SUCCESS = flag("alchemy.consumeCatalystOnSuccess",
            false, "Consume one catalyst on a correct recipe.");
    public static final Supplier<Boolean> ALCHEMY_CONSUME_FAILURE = flag("alchemy.consumeCatalystOnFailure",
            true, "Consume one catalyst on an incorrect recipe.");
    public static final Supplier<Boolean> ALCHEMY_FEEDBACK = flag("alchemy.produceStrangeMilk",
            true, "Produce strange milk with feedback for incorrect attempts.");
    public static final Supplier<Boolean> ALCHEMY_DYE_RECIPE = flag("alchemy.enableSameDyeRecipes",
            RecipeDefaults.get("alchemy.enableSameDyeRecipes"), "Enable the baseline dye recipe table.");
    public static final Supplier<List<? extends String>> ALCHEMY_DYE_RECIPES = recipeStrings("alchemy.dyeRecipes",
            "Baseline recipes as target=north,east,south,west. Fixed recipes take priority.", entry -> formula(entry, 1, 4));
    public static final Supplier<Boolean> ALCHEMY_SEEDED = flag("alchemy.enableSeededRecipes",
            RecipeDefaults.get("alchemy.enableSeededRecipes"), "Generate recipes for configured targets without an explicit recipe.");
    public static final Supplier<String> ALCHEMY_SALT = string("alchemy.seedSalt",
            RecipeDefaults.get("alchemy.seedSalt"), "Prefix mixed into the seeded recipe hash.");
    public static final Supplier<List<? extends String>> ALCHEMY_INPUTS = recipeStrings("alchemy.seededInputs",
            "Override the default seeded palette. Empty uses seededPalette.", GameplayConfig::productId);
    public static final Supplier<List<? extends String>> ALCHEMY_PALETTE = recipeStrings("alchemy.seededPalette",
            "Ordered default ingredient palette for seeded recipes.", GameplayConfig::productId);
    public static final Supplier<List<? extends String>> ALCHEMY_TARGETS = recipeStrings("alchemy.seededTargets",
            "Target product IDs for seeded recipes. @materials selects enabled non-dye materials.",
            entry -> entry.equals("@materials") || productId(entry));
    public static final Supplier<List<? extends String>> ALCHEMY_FIXED = recipeStrings("alchemy.fixedRecipes",
            "Fixed recipes as target=north,east,south,west.", entry -> formula(entry, 1, 4));
    public static final Supplier<List<? extends UnmodifiableConfig>> CRAFTING_RECIPES = recipeTables("crafting.recipes",
            "Minecraft recipe fields plus an id. A data pack recipe with the same ID takes priority.",
            entry -> productId(entry.getRaw("id")) && productId(entry.getRaw("type")));

    private GameplayConfig() {}

    static ForgeConfigSpec.Builder builder() {
        return BUILDER;
    }

    private static Supplier<Boolean> flag(String key, boolean value, String comment) {
        return rule(BUILDER.comment(comment).define(key, value));
    }

    private static Supplier<Integer> integer(String key, int value, int min, int max, String comment) {
        ForgeConfigSpec.IntValue option = BUILDER.comment(comment).defineInRange(key, value, min, max);
        return rule(option, config -> ((Number) config.get(option.getPath())).intValue());
    }

    private static Supplier<Double> decimal(String key, double value, double min, double max, String comment) {
        ForgeConfigSpec.DoubleValue option = BUILDER.comment(comment).defineInRange(key, value, min, max);
        return rule(option, config -> ((Number) config.get(option.getPath())).doubleValue());
    }

    private static Supplier<String> string(String key, String value, String comment) {
        return rule(BUILDER.comment(comment).define(key, value));
    }

    private static Supplier<List<? extends String>> strings(String key, List<String> value, String comment) {
        return rule(BUILDER.comment(comment).defineListAllowEmpty(key, value, element -> element instanceof String));
    }

    private static Supplier<List<? extends String>> recipeStrings(String key, String comment) {
        return recipeStrings(key, comment, entry -> true);
    }

    private static Supplier<List<? extends String>> recipeStrings(String key, String comment, Predicate<String> valid) {
        List<String> defaults = RecipeDefaults.get(key);
        return rule(BUILDER.comment(comment).defineListAllowEmpty(key, defaults,
                entry -> entry instanceof String text && valid.test(text)));
    }

    private static Supplier<List<? extends UnmodifiableConfig>> recipeTables(String key, String comment,
                                                                               Predicate<UnmodifiableConfig> valid) {
        List<UnmodifiableConfig> defaults = RecipeDefaults.get(key);
        return rule(BUILDER.comment(comment).defineListAllowEmpty(key, defaults,
                entry -> entry instanceof UnmodifiableConfig row && valid.test(row)));
    }

    private static boolean productId(Object value) {
        if (!(value instanceof String text)) return false;
        ResourceLocation id = ResourceLocation.tryParse(text);
        return id != null && !id.getPath().isEmpty();
    }

    private static boolean formula(String value, int leftSize, int rightSize) {
        String[] parts = value.split("=", -1);
        if (parts.length != 2) return false;
        return products(parts[0], leftSize) && products(parts[1], rightSize);
    }

    private static boolean products(String values, int count) {
        String[] ids = values.split(",", -1);
        if (ids.length != count) return false;
        for (String id : ids) {
            if (!productId(id.trim())) return false;
        }
        return true;
    }

    private static boolean separationEntry(UnmodifiableConfig row) {
        Object input = row.getRaw("input");
        if (!"@compounds".equals(input) && !productId(input)) return false;
        Object enabled = row.getRaw("enabled");
        if (Boolean.FALSE.equals(enabled)) return true;
        if (enabled != null && !(enabled instanceof Boolean)) return false;
        Object solid = row.getRaw("solid");
        Object fluid = row.getRaw("fluid");
        return ("none".equals(solid) || "@material".equals(solid) || productId(solid))
                && ("none".equals(fluid) || productId(fluid))
                && recipeNumber(row.getRaw("count"), 0, 64)
                && recipeNumber(row.getRaw("inputMb"), 1, Short.MAX_VALUE)
                && recipeNumber(row.getRaw("outputMb"), 0, Short.MAX_VALUE)
                && recipeNumber(row.getRaw("powerPerTick"), 0, Short.MAX_VALUE)
                && recipeNumber(row.getRaw("processTicks"), 1, Short.MAX_VALUE);
    }

    private static boolean recipeNumber(Object value, int min, int max) {
        return value == null || value instanceof Number number && number.doubleValue() == number.intValue()
                && number.intValue() >= min && number.intValue() <= max;
    }

    private static <T> Supplier<T> rule(ForgeConfigSpec.ConfigValue<T> value) {
        return rule(value, config -> config.get(value.getPath()));
    }

    private static <T> Supplier<T> rule(ForgeConfigSpec.ConfigValue<T> value, Function<UnmodifiableConfig, T> read) {
        return () -> {
            UnmodifiableConfig config = MaterialConfig.values();
            return config == null ? value.getDefault() : read.apply(config);
        };
    }
}
