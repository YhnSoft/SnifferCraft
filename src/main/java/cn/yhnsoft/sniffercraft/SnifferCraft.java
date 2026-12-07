package cn.yhnsoft.sniffercraft;

import cn.yhnsoft.sniffercraft.alchemy.AlchemyTable;
import cn.yhnsoft.sniffercraft.altar.SnifferAltarBlock;
import cn.yhnsoft.sniffercraft.incubator.SnifferIncubator;
import cn.yhnsoft.sniffercraft.sniffer.SnifferTraits;
import cn.yhnsoft.sniffercraft.sniffer.SnifferEggNetwork;
import cn.yhnsoft.sniffercraft.sniffer.SnifferProducts;
import cn.yhnsoft.sniffercraft.sniffer.SnifferStats;
import cn.yhnsoft.sniffercraft.separator.MilkSeparator;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowlFoodItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

// The value here should match an entry in the META-INF/mods.toml file
@Mod(SnifferCraft.MODID)
public class SnifferCraft
{
    // Define mod id in a common place for everything to reference
    public static final String MODID = "sniffercraft";
    // Directly reference a slf4j logger
    private static final Logger LOGGER = LogUtils.getLogger();
    // Create a Deferred Register to hold Blocks which will all be registered under the "sniffercraft" namespace
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    // Create a Deferred Register to hold Items which will all be registered under the "sniffercraft" namespace
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    // Create a Deferred Register to hold CreativeModeTabs which will all be registered under the "sniffercraft" namespace
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // Creates a new Block with the id "sniffercraft:example_block", combining the namespace and path
    public static final RegistryObject<Block> EXAMPLE_BLOCK = BLOCKS.register("example_block", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)));
    // Creates a new BlockItem with the id "sniffercraft:example_block", combining the namespace and path
    public static final RegistryObject<Item> EXAMPLE_BLOCK_ITEM = ITEMS.register("example_block", () -> new BlockItem(EXAMPLE_BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<Block> SNIFFER_ALTAR = BLOCKS.register("sniffer_altar",
            () -> new SnifferAltarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND)
                    .strength(3.5F, 6.0F).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Item> SNIFFER_ALTAR_ITEM = ITEMS.register("sniffer_altar",
            () -> new BlockItem(SNIFFER_ALTAR.get(), new Item.Properties()));
    public static final RegistryObject<Item> MUTATION_CATALYST = ITEMS.register("mutation_catalyst",
            () -> new MutationCatalystItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> TORCHFLOWER_SALAD = ITEMS.register("torchflower_salad",
            () -> new BowlFoodItem(new Item.Properties().stacksTo(1).craftRemainder(Items.BOWL)
                    .food(saladFood())) {
                @Override
                public FoodProperties getFoodProperties(ItemStack stack, LivingEntity entity) {
                    return saladFood();
                }
            });

    private static FoodProperties saladFood() {
        return new FoodProperties.Builder().nutrition(GameplayConfig.SALAD_NUTRITION.get())
                .saturationMod(GameplayConfig.SALAD_SATURATION.get().floatValue()).build();
    }

    public static final RegistryObject<CreativeModeTab> MAIN_TAB = CREATIVE_MODE_TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.sniffercraft.main"))
            .icon(() -> SnifferMilk.BUCKET.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(SnifferMilk.BUCKET.get());
                if (GameplayConfig.CATALYSTS.get()) output.accept(MUTATION_CATALYST.get());
                output.accept(TORCHFLOWER_SALAD.get());
                output.accept(SnifferIncubator.ITEM.get());
                output.accept(MilkSeparator.ITEM.get());
                output.accept(AlchemyTable.ITEM.get());
                output.accept(SNIFFER_ALTAR_ITEM.get());
                output.accept(SnifferIncubator.SPEED_CARD.get());
                var products = SnifferProducts.catalystProducts();
                for (var product : products) {
                    output.accept(SnifferMilk.createBucket(product));
                }
                if (GameplayConfig.CATALYSTS.get()) {
                    output.accept(MutationCatalystItem.createFor(SnifferStats.DEFAULT_PRODUCT));
                    for (var product : products) output.accept(MutationCatalystItem.createFor(product));
                }
            })
            .build());

    public SnifferCraft(FMLJavaModLoadingContext context)
    {
        IEventBus modEventBus = context.getModEventBus();
        SnifferEggNetwork.register();

        // Register the Deferred Register to the mod event bus so blocks get registered
        BLOCKS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so items get registered
        ITEMS.register(modEventBus);
        SnifferMilk.register(modEventBus);
        SnifferIncubator.register(modEventBus);
        SnifferTraits.register(modEventBus);
        MilkSeparator.register(modEventBus);
        AlchemyTable.register(modEventBus);
        // Register the Deferred Register to the mod event bus so tabs get registered
        CREATIVE_MODE_TABS.register(modEventBus);

        // Register ourselves for server and other game events we are interested in
        MinecraftForge.EVENT_BUS.register(this);

        // Register the item to a creative tab
        modEventBus.addListener(this::addCreative);

        MaterialConfig.load(FMLPaths.CONFIGDIR.get());
    }

    // Add the example block item to the building blocks tab
    private void addCreative(BuildCreativeModeTabContentsEvent event)
    {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS)
            event.accept(EXAMPLE_BLOCK_ITEM);
    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event)
    {
        // Do something when the server starts
        LOGGER.info("HELLO from server starting");
    }

    // You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents
    {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event)
        {
            // Some client setup code
            LOGGER.info("HELLO FROM CLIENT SETUP");
            LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
        }
    }
}
