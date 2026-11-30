package cn.yhnsoft.sniffer;

import cn.yhnsoft.SnifferCraft;
import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

/**
 * Everything the sniffer traits plugin into: archaeology eggs, hatching, breeding and the two traits
 * that already change behaviour.
 */
@Mod.EventBusSubscriber(modid = SnifferCraft.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SnifferTraits {
    /** How often an egg in a player's inventory is checked for missing traits, in ticks. */
    private static final int DEFAULT_TRAIT_INTERVAL = 20;
    private static final String SALAD_FED = "SnifferCraftTorchflowerSaladFed";
    private static final int VANILLA_BABY_TICKS = 24_000;
    private static final int VANILLA_BREEDING_COOLDOWN = 6_000;
    private static final int MIN_GROWTH_TICKS = 5 * 20;

    private static final DeferredRegister<Codec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, SnifferCraft.MODID);
    public static final RegistryObject<Codec<? extends IGlobalLootModifier>> ARCHAEOLOGY_EGG_STATS =
            LOOT_MODIFIERS.register("archaeology_sniffer_egg_stats", () -> SnifferEggLootModifier.CODEC);

    private SnifferTraits() {}

    public static void register(IEventBus modBus) {
        LOOT_MODIFIERS.register(modBus);
    }

    /** Keeps the traits of an egg item on the placed block, so the hatch can pass them on. */
    @SubscribeEvent
    public static void onEggPlaced(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !event.getPlacedBlock().is(Blocks.SNIFFER_EGG)) {
            return;
        }
        SnifferStats stats = heldStats(event.getEntity());
        if (stats == null) stats = SnifferStats.VANILLA;
        PlacedEggStats.get(level).remember(event.getPos(), stats);
        SnifferEggNetwork.update(level, event.getPos(), stats);
    }

    /** Eggs that were never given traits behave, and are recorded, as plain 1/1/1 eggs. */
    @Nullable
    private static SnifferStats heldStats(@Nullable Entity entity) {
        if (!(entity instanceof LivingEntity living)) {
            return null;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = living.getItemInHand(hand);
            if (stack.is(Items.SNIFFER_EGG)) {
                return SnifferStats.ofItem(stack);
            }
        }
        return null;
    }

    /** Writes the default 1/1/1 onto any sniffer egg that does not carry traits yet. */
    private static void giveDefaultTraits(ItemStack stack) {
        if (stack.is(Items.SNIFFER_EGG) && SnifferStats.fromItem(stack) == null) {
            SnifferStats.VANILLA.writeToItem(stack);
        }
    }

    /**
     * Items do not tick, so the default is filled in when an egg lands in a player's inventory, on the
     * cursor, or on the ground. That keeps every egg carrying the three explicit values.
     */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide
                || event.player.tickCount % DEFAULT_TRAIT_INTERVAL != 0) {
            return;
        }
        Player player = event.player;
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); ++slot) {
            giveDefaultTraits(inventory.getItem(slot));
        }
        if (player.containerMenu != null) {
            giveDefaultTraits(player.containerMenu.getCarried());
        }
    }

    @SubscribeEvent
    public static void onEggDropped(EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() && event.getEntity() instanceof ItemEntity itemEntity) {
            giveDefaultTraits(itemEntity.getItem());
        }
    }

    /** A broken egg can no longer hatch, so its pending traits are dropped with it. */
    @SubscribeEvent
    public static void onEggBroken(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getState().is(Blocks.SNIFFER_EGG)) {
            PlacedEggStats.get(level).forget(event.getPos());
            SnifferEggNetwork.remove(level, event.getPos());
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SnifferEggNetwork.syncDimension(player, player.serverLevel());
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SnifferEggNetwork.syncDimension(player, player.serverLevel());
        }
    }

    /** The vanilla egg block spawns a baby sniffer on the egg's own position; that is our handover. */
    @SubscribeEvent
    public static void onSnifferHatched(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getEntity() instanceof Sniffer sniffer) || !sniffer.isBaby()) {
            return;
        }
        SnifferStats stats = PlacedEggStats.get(level).take(sniffer.blockPosition());
        if (stats != null) {
            SnifferEggNetwork.remove(level, sniffer.blockPosition());
        }
        // Every sniffer carries the three values; an egg without data hatches as plain 1/1/1.
        SnifferStats newborn = stats == null ? SnifferStats.VANILLA : stats;
        newborn.writeToEntity(sniffer);
        applyGrowth(sniffer, newborn.growthSpeed());
    }

    @SubscribeEvent
    public static void onFeedSalad(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Sniffer sniffer) || !sniffer.isAlive()
                || !event.getItemStack().is(SnifferCraft.TORCHFLOWER_SALAD.get())) {
            return;
        }
        InteractionResult result = InteractionResult.SUCCESS;
        if (!event.getLevel().isClientSide) {
            var data = sniffer.getPersistentData();
            if (data.getBoolean(SALAD_FED)) {
                result = InteractionResult.FAIL;
            } else {
                data.putBoolean(SALAD_FED, true);
                Player player = event.getEntity();
                if (!player.getAbilities().instabuild) {
                    player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(event.getItemStack(), player,
                            new ItemStack(Items.BOWL)));
                }
                sniffer.playSound(SoundEvents.GENERIC_EAT, 1.0F, 1.0F);
                result = InteractionResult.CONSUME;
            }
        }
        event.setCancellationResult(result);
        event.setCanceled(true);
    }

    /** Attaches inherited traits to the vanilla breeding egg before it can be picked up. */
    public static boolean spawnBreedingEgg(ServerLevel level, Sniffer first, Sniffer second, ItemEntity egg) {
        var firstData = first.getPersistentData();
        var secondData = second.getPersistentData();
        int fedParents = (firstData.getBoolean(SALAD_FED) ? 1 : 0) + (secondData.getBoolean(SALAD_FED) ? 1 : 0);
        SnifferStats firstStats = SnifferStats.ofEntity(first);
        SnifferStats secondStats = SnifferStats.ofEntity(second);
        var random = first.getRandom();
        inheritEgg(level, egg.getItem(), firstStats, secondStats, random, fedParents);
        if (!level.addFreshEntity(egg)) return false;

        firstData.remove(SALAD_FED);
        secondData.remove(SALAD_FED);
        applyGrowth(first, firstStats.growthSpeed());
        applyGrowth(second, secondStats.growthSpeed());
        for (int i = 1; i < firstStats.eggsPerBreeding(); i++) {
            ItemStack extra = new ItemStack(Items.SNIFFER_EGG);
            inheritEgg(level, extra, firstStats, secondStats, random, fedParents);
            ItemEntity extraEgg = new ItemEntity(level, egg.getX(), egg.getY(), egg.getZ(), extra);
            extraEgg.setDefaultPickUpDelay();
            level.addFreshEntity(extraEgg);
        }
        return true;
    }

    private static void inheritEgg(ServerLevel level, ItemStack egg, SnifferStats firstStats, SnifferStats secondStats,
            RandomSource random, int fedParents) {
        SnifferStats.inherit(firstStats, secondStats, random, fedParents)
                .withProduct(SnifferProducts.hybrid(firstStats.product(), secondStats.product(), random, level))
                .writeToItem(egg);
    }

    @SubscribeEvent
    public static void onSnifferTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Sniffer sniffer) || sniffer.level().isClientSide) {
            return;
        }
        SnifferStats stats = SnifferStats.ofEntity(sniffer);
        if (stats.isVanilla()) {
            return;
        }
        applyGrowth(sniffer, stats.growthSpeed());
        applyProduction(sniffer, stats.productionSpeed());
    }

    /** Caps the vanilla timer at the trait's duration, leaving the one tick countdown to vanilla. */
    private static void applyGrowth(Sniffer sniffer, int growthSpeed) {
        if (growthSpeed <= SnifferStats.MINIMUM) return;
        int age = sniffer.getAge();
        if (age < 0) {
            int minAge = -growthDuration(VANILLA_BABY_TICKS, growthSpeed);
            if (age < minAge) sniffer.setAge(minAge);
        } else if (age > 0) {
            int maxAge = growthDuration(VANILLA_BREEDING_COOLDOWN, growthSpeed);
            if (age > maxAge) sniffer.setAge(maxAge);
        }
    }

    private static int growthDuration(int vanillaTicks, int speed) {
        int remaining = SnifferStats.MAXIMUM - speed;
        int range = SnifferStats.MAXIMUM - SnifferStats.MINIMUM;
        return MIN_GROWTH_TICKS + (vanillaTicks - MIN_GROWTH_TICKS) * remaining / (range * speed);
    }

    /** The dig cooldown lives in a brain memory ticked by vanilla, so shortening its timer digs sooner. */
    private static void applyProduction(Sniffer sniffer, int productionSpeed) {
        int extra = productionSpeed - 1;
        if (extra <= 0) {
            return;
        }
        Brain<Sniffer> brain = sniffer.getBrain();
        if (!brain.hasMemoryValue(MemoryModuleType.SNIFF_COOLDOWN)) {
            return;
        }
        long remaining = brain.getTimeUntilExpiry(MemoryModuleType.SNIFF_COOLDOWN) - extra;
        if (remaining <= 0) {
            brain.eraseMemory(MemoryModuleType.SNIFF_COOLDOWN);
        } else {
            brain.setMemoryWithExpiry(MemoryModuleType.SNIFF_COOLDOWN, Unit.INSTANCE, remaining);
        }
    }

    @SubscribeEvent
    public static void onEggTooltip(ItemTooltipEvent event) {
        if (!event.getItemStack().is(Items.SNIFFER_EGG)) {
            return;
        }
        SnifferStats stats = SnifferStats.ofItem(event.getItemStack());
        List<Component> tooltip = event.getToolTip();
        tooltip.add(Component.translatable("item.sniffercraft.sniffer_egg.traits").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.sniffercraft.sniffer_egg.product",
                SnifferProducts.displayName(stats.product())).withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("item.sniffercraft.sniffer_egg.yield", stats.yield())
                .withStyle(ChatFormatting.DARK_GREEN));
        tooltip.add(Component.translatable("item.sniffercraft.sniffer_egg.production", stats.productionSpeed())
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.sniffercraft.sniffer_egg.growth", stats.growthSpeed())
                .withStyle(ChatFormatting.GOLD));
    }
}
