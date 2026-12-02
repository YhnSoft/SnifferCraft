package cn.yhnsoft.sniffercraft.alchemy;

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

public final class AlchemyTable {
    private static final String ID = "alchemy_table";
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, SnifferCraft.MODID);
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, SnifferCraft.MODID);

    public static final RegistryObject<Block> BLOCK = SnifferCraft.BLOCKS.register(ID,
            () -> new AlchemyTableBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                    .strength(3.5F, 6.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> ITEM = SnifferCraft.ITEMS.register(ID,
            () -> new BlockItem(BLOCK.get(), new Item.Properties()));
    static final RegistryObject<BlockEntityType<AlchemyTableBlockEntity>> BLOCK_ENTITY =
            BLOCK_ENTITIES.register(ID,
                    () -> BlockEntityType.Builder.of(AlchemyTableBlockEntity::new, BLOCK.get()).build(null));
    static final RegistryObject<MenuType<AlchemyTableMenu>> MENU = MENUS.register(ID,
            () -> IForgeMenuType.create((id, inventory, buffer) -> new AlchemyTableMenu(id, inventory, null)));

    private AlchemyTable() {}

    public static void register(IEventBus bus) {
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
    }
}
