package cn.yhnsoft.incubator;

import cn.yhnsoft.SnifferCraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class SnifferIncubator {
    private static final String ID = "sniffer_incubator";
    public static final int ENERGY_CAPACITY = 32_000;
    /**
     * Speed of a powered hatch relative to a vanilla egg. The 24000-tick egg finishes in 6000 ticks,
     * and at {@link #BASE_POWER_PER_TICK} that is exactly one 96,000 FE hatch without any cards.
     */
    public static final int BASE_SPEED_MULTIPLIER = 4;
    /** Energy drawn per game tick while accelerating at {@link #BASE_SPEED_MULTIPLIER}. */
    public static final int BASE_POWER_PER_TICK = 16;
    /** Every installed speed card doubles the speed ... */
    public static final int SPEED_PER_CARD = 2;
    /** ... and multiplies the draw by 4, kept as a fraction so stacking stays exact. */
    public static final int POWER_PER_CARD_NUMERATOR = 4;
    public static final int POWER_PER_CARD_DENOMINATOR = 1;
    public static final int UPGRADE_SLOTS = 3;
    public static final TagKey<Item> UPGRADES = ItemTags.create(
            ResourceLocation.fromNamespaceAndPath(SnifferCraft.MODID, ID + "_upgrades"));

    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, SnifferCraft.MODID);
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, SnifferCraft.MODID);

    public static final RegistryObject<Block> BLOCK = SnifferCraft.BLOCKS.register(ID,
            () -> new IncubatorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                    .strength(3.5F, 6.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> ITEM = SnifferCraft.ITEMS.register(ID,
            () -> new BlockItem(BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPEED_CARD = SnifferCraft.ITEMS.register("speed_card",
            SpeedCardItem::new);
    public static final RegistryObject<BlockEntityType<IncubatorBlockEntity>> BLOCK_ENTITY = BLOCK_ENTITIES.register(ID,
            () -> BlockEntityType.Builder.of(IncubatorBlockEntity::new, BLOCK.get()).build(null));
    public static final RegistryObject<MenuType<IncubatorMenu>> MENU = MENUS.register(ID,
            () -> IForgeMenuType.create((containerId, inventory, buffer) -> new IncubatorMenu(containerId, inventory)));

    private SnifferIncubator() {}

    public static void register(IEventBus modBus) {
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
    }
}
