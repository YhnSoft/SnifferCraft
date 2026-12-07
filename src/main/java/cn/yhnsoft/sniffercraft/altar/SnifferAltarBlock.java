package cn.yhnsoft.sniffercraft.altar;

import cn.yhnsoft.sniffercraft.sniffer.SnifferStats;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.registries.ForgeRegistries;

public final class SnifferAltarBlock extends Block {
    private static final ResourceLocation BOSS_ID = ResourceLocation.fromNamespaceAndPath("snifferboss", "sniffer_boss");
    private static final int REQUIRED_TRAIT = 100;
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(0, 0, 0, 16, 3, 16),
            Block.box(3, 3, 3, 13, 11, 13),
            Block.box(0, 11, 0, 16, 16, 16));

    public SnifferAltarBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack egg = player.getItemInHand(hand);
        if (hit.getDirection() != Direction.UP || !egg.is(Items.SNIFFER_EGG)) return InteractionResult.PASS;
        BlockPos spawnPos = pos.above();
        if (!player.mayUseItemAt(spawnPos, Direction.UP, egg)) return InteractionResult.FAIL;
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;

        SnifferStats stats = SnifferStats.fromItem(egg);
        if (stats == null || stats.yield() != REQUIRED_TRAIT || stats.productionSpeed() != REQUIRED_TRAIT
                || stats.growthSpeed() != REQUIRED_TRAIT) {
            return reject(player, "traits");
        }

        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.containsKey(BOSS_ID) ? ForgeRegistries.ENTITY_TYPES.getValue(BOSS_ID) : null;
        if (type == null) return reject(player, "missing_boss");
        if (server.isOutsideBuildHeight(spawnPos.above()) || !server.isEmptyBlock(spawnPos)) {
            return reject(player, "blocked");
        }
        if (!(type.create(server) instanceof Mob boss)) return reject(player, "failed");

        double x = pos.getX() + 0.5;
        double y = spawnPos.getY();
        double z = pos.getZ() + 0.5;
        boss.moveTo(x, y, z, player.getYRot() + 180.0F, 0);
        if (!server.noCollision(boss) || !server.getWorldBorder().isWithinBounds(boss.getBoundingBox())
                || !server.getEntities(boss, boss.getBoundingBox(), entity -> entity.getType() == type).isEmpty()) {
            return reject(player, "blocked");
        }

        ForgeEventFactory.onFinalizeSpawn(boss, server, server.getCurrentDifficultyAt(spawnPos), MobSpawnType.TRIGGERED, null, null);
        boss.setPersistenceRequired();
        if (!server.addFreshEntity(boss)) return reject(player, "failed");

        if (!player.getAbilities().instabuild) egg.shrink(1);
        server.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y + 0.55, z, 48, 0.65, 0.65, 0.65, 0.13);
        server.playSound(null, pos, SoundEvents.SNIFFER_EGG_HATCH, SoundSource.BLOCKS, 1.0F, 0.75F);
        player.displayClientMessage(Component.translatable("message.sniffercraft.sniffer_altar.summoned"), true);
        return InteractionResult.CONSUME;
    }

    private static InteractionResult reject(Player player, String reason) {
        player.displayClientMessage(Component.translatable("message.sniffercraft.sniffer_altar." + reason), true);
        return InteractionResult.FAIL;
    }
}
