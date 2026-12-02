package cn.yhnsoft.sniffercraft;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.logging.LogUtils;
import java.util.LinkedHashMap;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

@Mod.EventBusSubscriber(modid = SnifferCraft.MODID)
public final class ConfiguredCraftingRecipes {
    private static final Logger LOGGER = LogUtils.getLogger();

    private ConfiguredCraftingRecipes() {}

    @SubscribeEvent
    public static void register(AddReloadListenerEvent event) {
        RecipeManager manager = event.getServerResources().getRecipeManager();
        event.addListener((ResourceManagerReloadListener) resources -> apply(manager, event.getConditionContext()));
    }

    static void apply(RecipeManager manager, ICondition.IContext conditions) {
        var combined = new LinkedHashMap<ResourceLocation, Recipe<?>>();
        manager.getRecipes().forEach(recipe -> combined.put(recipe.getId(), recipe));
        var recipes = GameplayConfig.CRAFTING_RECIPES.get();
        for (UnmodifiableConfig entry : recipes) {
            Object name = entry.getRaw("id");
            ResourceLocation id = name instanceof String text ? ResourceLocation.tryParse(text) : null;
            if (id == null || id.getPath().isEmpty()) {
                LOGGER.warn("Ignoring a crafting recipe without a valid id");
                continue;
            }
            if (combined.containsKey(id)) continue;
            Recipe<?> recipe;
            try {
                recipe = read(id, entry, conditions);
            } catch (RuntimeException exception) {
                LOGGER.warn("Invalid SnifferCraft crafting recipe {}: {}", id, exception.getMessage());
                recipe = recover(id, conditions);
            }
            if (recipe != null) combined.put(id, recipe);
        }
        if (combined.size() != manager.getRecipes().size()) manager.replaceRecipes(combined.values());
    }

    @Nullable
    private static Recipe<?> recover(ResourceLocation id, ICondition.IContext conditions) {
        List<? extends UnmodifiableConfig> defaults = RecipeDefaults.get("crafting.recipes");
        for (UnmodifiableConfig entry : defaults) {
            if (!id.toString().equals(entry.getRaw("id"))) continue;
            try {
                Recipe<?> recipe = read(id, entry, conditions);
                if (recipe != null) LOGGER.warn("Using the default SnifferCraft crafting recipe {}", id);
                return recipe;
            } catch (RuntimeException error) {
                LOGGER.error("Could not restore the default SnifferCraft crafting recipe {}: {}", id, error.getMessage());
                return null;
            }
        }
        return null;
    }

    @Nullable
    private static Recipe<?> read(ResourceLocation id, UnmodifiableConfig entry, ICondition.IContext conditions) {
        JsonObject json = toJson(entry).getAsJsonObject();
        json.remove("id");
        return CraftingHelper.processConditions(json, "conditions", conditions)
                ? RecipeManager.fromJson(id, json, conditions) : null;
    }

    private static JsonElement toJson(Object value) {
        if (value instanceof UnmodifiableConfig table) {
            JsonObject object = new JsonObject();
            table.valueMap().forEach((key, entry) -> object.add(key, toJson(entry)));
            return object;
        }
        if (value instanceof List<?> list) {
            JsonArray array = new JsonArray();
            list.forEach(entry -> array.add(toJson(entry)));
            return array;
        }
        if (value instanceof String text) return new JsonPrimitive(text);
        if (value instanceof Number number) return new JsonPrimitive(number);
        if (value instanceof Boolean flag) return new JsonPrimitive(flag);
        throw new IllegalArgumentException("Unsupported recipe value: " + value);
    }
}
