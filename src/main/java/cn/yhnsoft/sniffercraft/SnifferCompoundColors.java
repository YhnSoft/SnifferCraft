package cn.yhnsoft.sniffercraft;

import cn.yhnsoft.sniffercraft.sniffer.SnifferProducts;
import com.mojang.logging.LogUtils;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.slf4j.Logger;

@Mod.EventBusSubscriber(modid = SnifferCraft.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SnifferCompoundColors {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation COMPOUND = ResourceLocation.fromNamespaceAndPath(SnifferCraft.MODID, "compound");
    private static final ResourceLocation MATERIAL = ResourceLocation.fromNamespaceAndPath(SnifferCraft.MODID, "material");
    private static final Palette FALLBACK = new Palette(0xFFE8E3EA, 0xFFACA3B5);
    private static final Map<ResourceLocation, Palette> CUSTOM_PALETTES = new ConcurrentHashMap<>();

    private record Palette(int main, int accent) {}

    private SnifferCompoundColors() {}

    @SubscribeEvent
    public static void registerProperties(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            var bucket = SnifferMilk.BUCKET.get();
            ItemProperties.register(bucket, COMPOUND, (stack, level, entity, seed) -> {
                ResourceLocation product = SnifferMilk.getProduct(stack);
                return SnifferProducts.dyeIndex(product) >= 0 || SnifferProducts.isCustomProduct(product) ? 1 : 0;
            });
            ItemProperties.register(bucket, MATERIAL, (stack, level, entity, seed) ->
                    SnifferProducts.materialModelIndex(SnifferMilk.getProduct(stack)));
        });
    }

    @SubscribeEvent
    public static void registerColors(RegisterColorHandlersEvent.Item event) {
        event.register(SnifferCompoundColors::color, SnifferMilk.BUCKET.get());
    }

    @SubscribeEvent
    public static void onModelsReloaded(ModelEvent.BakingCompleted event) {
        CUSTOM_PALETTES.clear();
    }

    private static int color(ItemStack stack, int layer) {
        if (layer != 1 && layer != 2) return -1;
        ResourceLocation product = SnifferMilk.getProduct(stack);
        Item item = BuiltInRegistries.ITEM.get(product);
        if (item instanceof DyeItem dye) {
            float[] rgb = dye.getDyeColor().getTextureDiffuseColors();
            return 0xFF000000 | Math.round(rgb[0] * 255) << 16
                    | Math.round(rgb[1] * 255) << 8 | Math.round(rgb[2] * 255);
        }
        if (!SnifferProducts.isCustomProduct(product)) return -1;

        Palette palette = CUSTOM_PALETTES.computeIfAbsent(product, id -> sample(id, item));
        return layer == 1 ? palette.main() : palette.accent();
    }

    private static Palette sample(ResourceLocation id, Item item) {
        try {
            return sampleItemModel(item);
        } catch (RuntimeException error) {
            LOGGER.warn("Unable to sample the milk palette for {}", id, error);
            return FALLBACK;
        }
    }

    private static Palette sampleItemModel(Item item) {
        var model = Minecraft.getInstance().getItemRenderer().getModel(item.getDefaultInstance(), null, null, 0);
        var quads = model.getQuads(null, null, RandomSource.create(0L), ModelData.EMPTY, null);
        List<TextureAtlasSprite> sprites = quads.stream().map(BakedQuad::getSprite).distinct().toList();
        Map<Integer, Integer> counts = new HashMap<>();
        for (TextureAtlasSprite sprite : sprites) countColors(sprite, counts);
        if (counts.isEmpty()) countColors(model.getParticleIcon(), counts);

        List<Integer> colors = counts.keySet().stream()
                .sorted(Comparator.<Integer>comparingInt(counts::get).reversed().thenComparingInt(Integer::intValue))
                .limit(2)
                .toList();
        if (colors.isEmpty()) return FALLBACK;
        return new Palette(colors.get(0), colors.get(colors.size() - 1));
    }

    private static void countColors(TextureAtlasSprite sprite, Map<Integer, Integer> counts) {
        var contents = sprite.contents();
        if (contents.name().equals(MissingTextureAtlasSprite.getLocation())) return;
        for (int y = 0; y < contents.height(); y++) {
            for (int x = 0; x < contents.width(); x++) {
                int abgr = sprite.getPixelRGBA(0, x, y);
                if (abgr >>> 24 < 128) continue;
                int argb = 0xFF000000 | (abgr & 0xFF) << 16 | (abgr & 0xFF00) | (abgr >>> 16 & 0xFF);
                counts.merge(argb, 1, Integer::sum);
            }
        }
    }
}
