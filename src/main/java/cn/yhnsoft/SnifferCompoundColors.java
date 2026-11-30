package cn.yhnsoft;

import cn.yhnsoft.sniffer.SnifferProducts;
import cn.yhnsoft.sniffer.SnifferStats;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = SnifferCraft.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SnifferCompoundColors {
    private static final ResourceLocation COMPOUND = ResourceLocation.fromNamespaceAndPath(SnifferCraft.MODID, "compound");
    private static final int FALLBACK_COLOR = 0xFFE8E3EA;
    private static final Map<ResourceLocation, Palette> PALETTES = new HashMap<>();

    private record Palette(int main, int accent) {}

    private SnifferCompoundColors() {}

    @SubscribeEvent
    public static void registerProperty(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(SnifferMilk.BUCKET.get(), COMPOUND,
                (stack, level, entity, seed) -> SnifferStats.DEFAULT_PRODUCT.equals(SnifferMilk.getProduct(stack)) ? 0 : 1));
    }

    @SubscribeEvent
    public static void registerColors(RegisterColorHandlersEvent.Item event) {
        event.register(SnifferCompoundColors::color, SnifferMilk.BUCKET.get());
    }

    @SubscribeEvent
    public static void onModelsReloaded(ModelEvent.BakingCompleted event) {
        PALETTES.clear();
    }

    private static int color(ItemStack stack, int layer) {
        if (layer != 1 && layer != 2) return -1;
        ResourceLocation product = SnifferMilk.getProduct(stack);
        if (SnifferStats.DEFAULT_PRODUCT.equals(product)) return -1;
        Palette palette = PALETTES.computeIfAbsent(product, SnifferCompoundColors::sample);
        return layer == 1 ? palette.main() : palette.accent();
    }

    private static Palette sample(ResourceLocation product) {
        Item material = BuiltInRegistries.ITEM.get(product);
        if (material instanceof DyeItem dye) {
            float[] rgb = dye.getDyeColor().getTextureDiffuseColors();
            int color = 0xFF000000 | Math.round(rgb[0] * 255) << 16
                    | Math.round(rgb[1] * 255) << 8 | Math.round(rgb[2] * 255);
            return new Palette(color, color);
        }

        Block ore = SnifferProducts.oreBlock(product);
        if (ore != null) {
            Set<Integer> background = new HashSet<>();
            for (TextureAtlasSprite sprite : sideSprites(hostRock(ore))) {
                forEachColor(sprite, background::add);
            }
            Palette palette = dominantColors(sideSprites(ore), background);
            if (palette != null) return palette;
        }
        var model = Minecraft.getInstance().getItemRenderer().getModel(material.getDefaultInstance(), null, null, 0);
        Palette palette = dominantColors(List.of(model.getParticleIcon()), Set.of());
        return palette == null ? new Palette(FALLBACK_COLOR, FALLBACK_COLOR) : palette;
    }

    private static Block hostRock(Block ore) {
        String path = BuiltInRegistries.BLOCK.getKey(ore).getPath();
        if (path.contains("deepslate")) return Blocks.DEEPSLATE;
        if (path.contains("nether") || ore == Blocks.ANCIENT_DEBRIS) return Blocks.NETHERRACK;
        if (path.startsWith("end_") || path.contains("end_stone")) return Blocks.END_STONE;
        return Blocks.STONE;
    }

    private static List<TextureAtlasSprite> sideSprites(Block block) {
        var state = block.defaultBlockState();
        var model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        var random = RandomSource.create(0L);
        List<BakedQuad> quads = model.getQuads(state, Direction.NORTH, random, ModelData.EMPTY, null);
        if (quads.isEmpty()) {
            quads = model.getQuads(state, null, random, ModelData.EMPTY, null);
        }
        return quads.isEmpty() ? List.of(model.getParticleIcon())
                : quads.stream().map(BakedQuad::getSprite).distinct().toList();
    }

    private static Palette dominantColors(List<TextureAtlasSprite> sprites, Set<Integer> background) {
        Map<Integer, Integer> counts = new HashMap<>();
        for (TextureAtlasSprite sprite : sprites) {
            forEachColor(sprite, color -> {
                if (!background.contains(color)) counts.merge(color, 1, Integer::sum);
            });
        }
        List<Integer> colors = counts.keySet().stream()
                .sorted(Comparator.<Integer>comparingInt(counts::get).reversed().thenComparingInt(Integer::intValue))
                .limit(2).toList();
        if (colors.isEmpty()) return null;
        return new Palette(colors.get(0), colors.get(colors.size() - 1));
    }

    private static void forEachColor(TextureAtlasSprite sprite, IntConsumer consumer) {
        var contents = sprite.contents();
        if (contents.name().equals(MissingTextureAtlasSprite.getLocation())) return;
        for (int y = 0; y < contents.height(); y++) {
            for (int x = 0; x < contents.width(); x++) {
                int abgr = sprite.getPixelRGBA(0, x, y);
                if ((abgr >>> 24) >= 128) {
                    consumer.accept(0xFF000000 | (abgr & 0xFF) << 16 | (abgr & 0xFF00) | ((abgr >>> 16) & 0xFF));
                }
            }
        }
    }
}
