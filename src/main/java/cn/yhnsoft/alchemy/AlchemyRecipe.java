package cn.yhnsoft.alchemy;

import cn.yhnsoft.sniffer.SnifferProducts;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;

final class AlchemyRecipe {
    static final int SIZE = 4;

    private AlchemyRecipe() {}

    static AlchemyFeedback evaluate(long seed, ResourceLocation product, int[] supplied) {
        int dye = SnifferProducts.dyeIndex(product);
        String recipeKey = "sniffercraft:alchemy:" + seed + ":" + product;
        long recipeBits = UUID.nameUUIDFromBytes(recipeKey.getBytes(StandardCharsets.UTF_8)).getLeastSignificantBits();
        int[] remainingExpected = new int[SnifferProducts.dyeCount()];
        int[] remainingSupplied = new int[SnifferProducts.dyeCount()];
        int blue = 0;
        for (int slot = 0; slot < SIZE; slot++) {
            int expected = dye >= 0 ? dye : (int) (recipeBits >>> (slot * 4) & 15);
            if (expected == supplied[slot]) {
                blue++;
            } else {
                remainingExpected[expected]++;
                remainingSupplied[supplied[slot]]++;
            }
        }
        int green = 0;
        for (int color = 0; color < remainingExpected.length; color++) {
            green += Math.min(remainingExpected[color], remainingSupplied[color]);
        }
        return new AlchemyFeedback(SIZE - blue - green, green, blue);
    }
}
