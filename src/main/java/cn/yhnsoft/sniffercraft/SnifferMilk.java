package cn.yhnsoft.sniffercraft;

import cn.yhnsoft.sniffercraft.alchemy.AlchemyFeedback;
import cn.yhnsoft.sniffercraft.sniffer.SnifferProducts;
import cn.yhnsoft.sniffercraft.sniffer.SnifferStats;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

public final class SnifferMilk {
    private static final String PRODUCT_TAG = "CompoundProduct";
    private static final String FEEDBACK_TAG = "AlchemyFeedback";
    private static final String MATERIAL_FAILURES = "SnifferCraftMaterialMilkFailures";
    private static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, SnifferCraft.MODID);
    private static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(ForgeRegistries.FLUIDS, SnifferCraft.MODID);

    public static final RegistryObject<Item> BUCKET = SnifferCraft.ITEMS.register("sniffer_milk_bucket",
            () -> new SnifferMilkBucketItem(new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET)));
    public static final RegistryObject<FluidType> TYPE = FLUID_TYPES.register("sniffer_milk",
            () -> new FluidType(FluidType.Properties.create().sound(SoundActions.BUCKET_FILL, SoundEvents.COW_MILK)) {
                @Override
                public ItemStack getBucket(FluidStack stack) {
                    AlchemyFeedback feedback = getFeedback(stack);
                    if (feedback == null) return collectProduct(getProduct(stack));
                    ItemStack bucket = createBucket(SnifferStats.DEFAULT_PRODUCT);
                    bucket.getOrCreateTag().put(FEEDBACK_TAG, feedback.save());
                    return bucket;
                }

                @Override
                public Component getDescription(FluidStack stack) {
                    return getFeedback(stack) == null ? getFluidName(getProduct(stack)) : strangeMilkName();
                }

                @Override
                public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                    ResourceLocation texture = ResourceLocation.fromNamespaceAndPath(SnifferCraft.MODID, "block/sniffer_milk");
                    consumer.accept(new IClientFluidTypeExtensions() {
                        @Override
                        public ResourceLocation getStillTexture() {
                            return texture;
                        }

                        @Override
                        public ResourceLocation getFlowingTexture() {
                            return texture;
                        }
                    });
                }
            });
    public static final RegistryObject<Fluid> FLUID = FLUIDS.register("sniffer_milk", StorageFluid::new);

    private SnifferMilk() {}

    static ItemStack createBucket(ResourceLocation product) {
        ItemStack bucket = BUCKET.get().getDefaultInstance();
        product = SnifferProducts.normalize(product);
        if (!SnifferStats.DEFAULT_PRODUCT.equals(product)) {
            bucket.getOrCreateTag().putString(PRODUCT_TAG, product.toString());
        }
        return bucket;
    }

    public static ResourceLocation getProduct(ItemStack bucket) {
        if (bucket.getItem() instanceof BucketItem) {
            ResourceLocation id = SnifferProducts.directFluidProduct(bucket.getItem());
            return id == null ? SnifferStats.DEFAULT_PRODUCT : id;
        }
        return readProduct(bucket.getTag());
    }

    public static ResourceLocation getProduct(FluidStack milk) {
        if (!milk.isEmpty() && milk.getFluid() != FLUID.get()) {
            ResourceLocation id = BuiltInRegistries.FLUID.getKey(milk.getFluid());
            return SnifferProducts.directFluid(id) == null ? SnifferStats.DEFAULT_PRODUCT : id;
        }
        return readProduct(milk.getTag());
    }

    static boolean isMaterialMilk(ItemStack stack) {
        return getFeedback(stack) == null && isMaterial(getProduct(stack));
    }

    private static boolean isMaterial(ResourceLocation product) {
        return !SnifferStats.DEFAULT_PRODUCT.equals(product) && SnifferProducts.dyeIndex(product) < 0;
    }

    public static Component getFluidName(ResourceLocation product) {
        return SnifferStats.DEFAULT_PRODUCT.equals(product) ? TYPE.get().getDescription() : getCompoundName(product);
    }

    static Component getCompoundName(ResourceLocation product) {
        if (SnifferProducts.directFluid(product) != null) return SnifferProducts.compoundMaterialName(product);
        return Component.translatable("item.sniffercraft.sniffer_compound", SnifferProducts.compoundMaterialName(product));
    }

    private static ItemStack collectProduct(ResourceLocation product) {
        Fluid fluid = SnifferProducts.directFluid(product);
        return fluid == null ? createBucket(product)
                : FluidUtil.getFilledBucket(new FluidStack(fluid, FluidType.BUCKET_VOLUME));
    }

    public static FluidStack createProductFluid(ResourceLocation product, int amount) {
        Fluid fluid = SnifferProducts.directFluid(product);
        return fluid == null ? createFluid(product, amount) : new FluidStack(fluid, amount);
    }

    public static FluidStack createFluid(ResourceLocation product, int amount) {
        FluidStack milk = new FluidStack(FLUID.get(), amount);
        product = SnifferProducts.normalize(product);
        if (!SnifferStats.DEFAULT_PRODUCT.equals(product)) {
            milk.getOrCreateTag().putString(PRODUCT_TAG, product.toString());
        }
        return milk;
    }

    static FluidStack createFluid(ItemStack bucket, int amount) {
        AlchemyFeedback feedback = getFeedback(bucket);
        return feedback == null ? createProductFluid(getProduct(bucket), amount) : createStrangeMilk(feedback, amount);
    }

    public static FluidStack createStrangeMilk(AlchemyFeedback feedback, int amount) {
        FluidStack milk = new FluidStack(FLUID.get(), amount);
        milk.getOrCreateTag().put(FEEDBACK_TAG, feedback.save());
        return milk;
    }

    public static Component strangeMilkName() {
        return Component.translatable("fluid_type.sniffercraft.strange_sniffer_milk");
    }

    @Nullable
    public static AlchemyFeedback getFeedback(FluidStack milk) {
        return readFeedback(milk.getTag());
    }

    @Nullable
    public static AlchemyFeedback getFeedback(ItemStack bucket) {
        return readFeedback(bucket.getTag());
    }

    @Nullable
    private static AlchemyFeedback readFeedback(@Nullable CompoundTag tag) {
        return tag != null && tag.contains(FEEDBACK_TAG, Tag.TAG_COMPOUND)
                ? AlchemyFeedback.load(tag.getCompound(FEEDBACK_TAG)) : null;
    }

    private static ResourceLocation readProduct(@Nullable CompoundTag tag) {
        return tag == null || !tag.contains(PRODUCT_TAG, Tag.TAG_STRING) ? SnifferStats.DEFAULT_PRODUCT
                : SnifferProducts.normalize(ResourceLocation.tryParse(tag.getString(PRODUCT_TAG)));
    }

    static void register(IEventBus modBus) {
        FLUID_TYPES.register(modBus);
        FLUIDS.register(modBus);
        MinecraftForge.EVENT_BUS.addListener(SnifferMilk::interactWithSniffer);
    }

    private static void interactWithSniffer(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Sniffer sniffer) || !sniffer.isAlive()) {
            return;
        }

        ItemStack stack = event.getItemStack();
        if (GameplayConfig.ENABLE_FEED.get() && (stack.is(BUCKET.get()) || stack.getItem() instanceof BucketItem)
                && isMaterialMilk(stack)) {
            InteractionResult result = event.getLevel().isClientSide
                    ? InteractionResult.SUCCESS : feedMaterialMilk(event, sniffer, getProduct(stack));
            event.setCancellationResult(result);
            event.setCanceled(true);
            return;
        }
        if (!GameplayConfig.MILKING.get() || (sniffer.isBaby() && !GameplayConfig.MILK_BABIES.get())
                || !stack.is(Items.BUCKET)) return;

        var player = event.getEntity();
        if (!event.getLevel().isClientSide) {
            event.getLevel().playSound(null, sniffer, SoundEvents.COW_MILK, SoundSource.NEUTRAL, 1.0F, 1.0F);
            ItemStack product = collectProduct(SnifferStats.ofEntity(sniffer).product());
            ItemStack filled = ItemUtils.createFilledResult(event.getItemStack(), player, product);
            player.setItemInHand(event.getHand(), filled);
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        event.setCanceled(true);
    }

    private static InteractionResult feedMaterialMilk(PlayerInteractEvent.EntityInteract event, Sniffer sniffer,
            ResourceLocation material) {
        var player = event.getEntity();
        CompoundTag data = sniffer.getPersistentData();
        int failures = data.getInt(MATERIAL_FAILURES);
        int limit = GameplayConfig.FEED_LIMIT.get();
        if (limit > 0 && failures >= limit) {
            player.displayClientMessage(Component.translatable("message.sniffercraft.material_milk.refused", limit), true);
            return InteractionResult.FAIL;
        }
        SnifferStats stats = SnifferStats.ofEntity(sniffer);
        if (material.equals(stats.product())) {
            player.displayClientMessage(Component.translatable("message.sniffercraft.material_milk.already",
                    getCompoundName(material)), true);
            return InteractionResult.FAIL;
        }

        if (GameplayConfig.FEED_CONSUME.get() && !player.getAbilities().instabuild) {
            player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(event.getItemStack(), player,
                    new ItemStack(Items.BUCKET)));
        }
        event.getLevel().playSound(null, sniffer, SoundEvents.GENERIC_DRINK, SoundSource.NEUTRAL, 1.0F, 1.0F);
        if (sniffer.getRandom().nextFloat() < GameplayConfig.FEED_CHANCE.get()) {
            stats.withProduct(material).writeToEntity(sniffer);
            data.remove(MATERIAL_FAILURES);
            player.displayClientMessage(Component.translatable("message.sniffercraft.material_milk.converted",
                    getCompoundName(material)), true);
        } else {
            if (failures < Integer.MAX_VALUE) failures++;
            data.putInt(MATERIAL_FAILURES, failures);
            Component failure = limit > 0
                    ? Component.translatable("message.sniffercraft.material_milk.failed", failures, limit)
                    : Component.translatable("message.sniffercraft.material_milk.failed_unlimited");
            player.displayClientMessage(failure, true);
        }
        return InteractionResult.CONSUME;
    }

    // A nonempty Forge FluidStack with no flow simulation, world block, or world placement.
    private static final class StorageFluid extends Fluid {
        @Override
        public FluidType getFluidType() {
            return TYPE.get();
        }

        @Override
        public Item getBucket() {
            return BUCKET.get();
        }

        @Override
        protected BlockState createLegacyBlock(FluidState state) {
            // Forge checks this mapping before its generic placement code may drain a container.
            return Blocks.AIR.defaultBlockState();
        }

        @Override
        protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid other, Direction direction) {
            return true;
        }

        @Override
        protected Vec3 getFlow(BlockGetter level, BlockPos pos, FluidState state) {
            return Vec3.ZERO;
        }

        @Override
        public int getTickDelay(LevelReader level) {
            return 0;
        }

        @Override
        protected float getExplosionResistance() {
            return 0;
        }

        @Override
        public float getHeight(FluidState state, BlockGetter level, BlockPos pos) {
            return 0;
        }

        @Override
        public float getOwnHeight(FluidState state) {
            return 0;
        }

        @Override
        public boolean isSource(FluidState state) {
            return true;
        }

        @Override
        public int getAmount(FluidState state) {
            return 8;
        }

        @Override
        public VoxelShape getShape(FluidState state, BlockGetter level, BlockPos pos) {
            return Shapes.empty();
        }
    }
}
