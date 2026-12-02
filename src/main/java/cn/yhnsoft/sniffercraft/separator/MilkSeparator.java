package cn.yhnsoft.sniffercraft.separator;

import cn.yhnsoft.sniffercraft.SnifferCraft;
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

public final class MilkSeparator {
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, SnifferCraft.MODID);
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, SnifferCraft.MODID);

    public static final RegistryObject<Block> BLOCK = SnifferCraft.BLOCKS.register("milk_separator",
            () -> new MilkSeparatorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                    .strength(3.5F, 6.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> ITEM = SnifferCraft.ITEMS.register("milk_separator",
            () -> new BlockItem(BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<MilkSeparatorBlockEntity>> BLOCK_ENTITY =
            BLOCK_ENTITIES.register("milk_separator",
                    () -> BlockEntityType.Builder.of(MilkSeparatorBlockEntity::new, BLOCK.get()).build(null));
    public static final RegistryObject<MenuType<MilkSeparatorMenu>> MENU = MENUS.register("milk_separator",
            () -> IForgeMenuType.create((id, inventory, buffer) -> new MilkSeparatorMenu(id, inventory)));

    private MilkSeparator() {}

    public static void register(IEventBus modBus) {
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
    }
}
