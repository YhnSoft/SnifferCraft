package cn.yhnsoft.sniffercraft.alchemy;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

public record AlchemyFeedback(int red, int green, int blue) {
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Red", red);
        tag.putInt("Green", green);
        tag.putInt("Blue", blue);
        return tag;
    }

    public static AlchemyFeedback load(CompoundTag tag) {
        return new AlchemyFeedback(tag.getInt("Red"), tag.getInt("Green"), tag.getInt("Blue"));
    }

    public Component description() {
        return Component.translatable("gui.sniffercraft.alchemy_table.feedback", red, green, blue);
    }
}
