package cn.yhnsoft.mixin;

import cn.yhnsoft.sniffer.SnifferTraits;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Sniffer.class)
abstract class SnifferBreedingMixin {
    @Redirect(method = "spawnChildFromBreeding", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean sniffercraft$spawnBreedingEgg(ServerLevel level, Entity entity, ServerLevel breedingLevel,
            Animal mate) {
        if (mate instanceof Sniffer second && entity instanceof ItemEntity egg) {
            return SnifferTraits.spawnBreedingEgg(level, (Sniffer) (Object) this, second, egg);
        }
        return level.addFreshEntity(entity);
    }
}
