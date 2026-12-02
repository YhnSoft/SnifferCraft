package cn.yhnsoft.sniffercraft.incubator;

import cn.yhnsoft.sniffercraft.SnifferCraft;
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
