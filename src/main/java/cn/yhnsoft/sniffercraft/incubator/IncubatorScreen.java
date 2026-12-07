package cn.yhnsoft.sniffercraft.incubator;

import cn.yhnsoft.sniffercraft.GameplayConfig;
import cn.yhnsoft.sniffercraft.SnifferCraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = SnifferCraft.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class IncubatorScreen extends AbstractContainerScreen<IncubatorMenu> {
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            SnifferCraft.MODID, "textures/gui/sniffer_incubator.png");
    private static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath(
            SnifferCraft.MODID, "textures/gui/sniffer_incubator_icon.png");
    private static final int ICON_TEXTURE_SIZE = 16;
    private static final int ICON_SIZE = 32;
    private static final int ICON_Y = 26;

    private static final int FE_X = 150;
    private static final int FE_Y = 22;
    private static final int FE_WIDTH = 12;
    private static final int FE_HEIGHT = 56;
    /** Eases the drawn gauge toward the synced value so single-tick steps do not flicker. */
    private static final float FE_SMOOTHING = 0.25F;
    /** Negative until the first frame, so opening the screen snaps instead of animating from empty. */
    private float displayedFill = -1;

    private IncubatorScreen(IncubatorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = IncubatorMenu.WIDTH;
        imageHeight = IncubatorMenu.HEIGHT;
        inventoryLabelY = IncubatorMenu.PLAYER_Y - 12;
    }

    @SubscribeEvent
    public static void registerScreen(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(SnifferIncubator.MENU.get(), IncubatorScreen::new));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (isHovering(FE_X, FE_Y, FE_WIDTH, FE_HEIGHT, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable("gui.sniffercraft.sniffer_incubator.energy",
                    menu.getEnergyStored(), GameplayConfig.INCUBATOR_CAPACITY.get()), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);
        graphics.blit(ICON, leftPos + (imageWidth - ICON_SIZE) / 2, topPos + ICON_Y,
                ICON_SIZE, ICON_SIZE, 0, 0, ICON_TEXTURE_SIZE, ICON_TEXTURE_SIZE, ICON_TEXTURE_SIZE, ICON_TEXTURE_SIZE);
        float target = (float) menu.getEnergyStored() * FE_HEIGHT / GameplayConfig.INCUBATOR_CAPACITY.get();
        if (displayedFill < 0) {
            displayedFill = target;
        } else {
            displayedFill += (target - displayedFill) * FE_SMOOTHING;
        }
        int fillHeight = displayedFill < 0.5F ? 0 : Math.min(FE_HEIGHT, (int) Math.ceil(displayedFill));
        if (fillHeight > 0) {
            int bottom = topPos + FE_Y + FE_HEIGHT;
            graphics.fillGradient(leftPos + FE_X, bottom - fillHeight, leftPos + FE_X + FE_WIDTH, bottom,
                    0xFFFF7777, 0xFFB51C32);
        }
    }
}
