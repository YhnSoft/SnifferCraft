package cn.yhnsoft.sniffercraft.separator;

import cn.yhnsoft.sniffercraft.GameplayConfig;
import cn.yhnsoft.sniffercraft.SnifferCraft;
import cn.yhnsoft.sniffercraft.SnifferMilk;
import java.util.List;
import java.util.Optional;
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
public final class MilkSeparatorScreen extends AbstractContainerScreen<MilkSeparatorMenu> {
    private static final ResourceLocation FRAME = ResourceLocation.fromNamespaceAndPath(
            SnifferCraft.MODID, "textures/gui/sniffer_incubator.png");
    private static final ResourceLocation CENTER_ICON = ResourceLocation.fromNamespaceAndPath(
            SnifferCraft.MODID, "textures/gui/milk_separator_icon.png");
    private static final int WORK_AREA_LEFT = 6;
    private static final int WORK_AREA_TOP = 19;
    private static final int WORK_AREA_RIGHT = 170;
    private static final int WORK_AREA_BOTTOM = 82;
    private static final int INPUT_TANK_X = 11;
    private static final int OUTPUT_TANK_X = 130;
    private static final int TANK_Y = 32;
    private static final int TANK_WIDTH = 12;
    private static final int TANK_HEIGHT = 48;
    private static final int ICON_SIZE = 48;
    private static final int ICON_TEXTURE_SIZE = 16;
    private static final int FLOW_CENTER_Y = TANK_Y + TANK_HEIGHT / 2;
    private static final int GAUGE_WIDTH = 48;
    private static final int GAUGE_X = (MilkSeparatorMenu.WIDTH - GAUGE_WIDTH) / 2;
    private static final int GAUGE_Y = 21;
    private static final int GAUGE_HEIGHT = 10;

    private MilkSeparatorScreen(MilkSeparatorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = MilkSeparatorMenu.WIDTH;
        imageHeight = MilkSeparatorMenu.HEIGHT;
        inventoryLabelY = MilkSeparatorMenu.PLAYER_Y - 12;
    }

    @SubscribeEvent
    public static void registerScreen(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(MilkSeparator.MENU.get(), MilkSeparatorScreen::new));
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.blit(FRAME, x, y, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);
        // Replace the incubator controls inside the inset, leaving its frame and inventory intact.
        g.blit(FRAME, x + WORK_AREA_LEFT, y + WORK_AREA_TOP,
                WORK_AREA_RIGHT - WORK_AREA_LEFT, WORK_AREA_BOTTOM - WORK_AREA_TOP,
                WORK_AREA_LEFT, WORK_AREA_TOP, 1, 1, imageWidth, imageHeight);

        drawLabel(g, Component.translatable("gui.sniffercraft.milk_separator.input"), x + 28, y + 21);
        drawLabel(g, Component.translatable("gui.sniffercraft.milk_separator.products"), x + 147, y + 21);

        drawGauges(g, x + GAUGE_X, y + GAUGE_Y);
        g.blit(CENTER_ICON, x + (imageWidth - ICON_SIZE) / 2, y + FLOW_CENTER_Y - ICON_SIZE / 2,
                ICON_SIZE, ICON_SIZE, 0, 0, ICON_TEXTURE_SIZE, ICON_TEXTURE_SIZE, ICON_TEXTURE_SIZE, ICON_TEXTURE_SIZE);
        drawTank(g, x + INPUT_TANK_X, y + TANK_Y, menu.getInputAmount());
        drawTank(g, x + OUTPUT_TANK_X, y + TANK_Y, menu.getOutputAmount());
        for (int[] slot : MilkSeparatorMenu.MACHINE_POSITIONS) {
            g.blit(FRAME, x + slot[0] - 1, y + slot[1] - 1,
                    MilkSeparatorMenu.PLAYER_X - 1, MilkSeparatorMenu.PLAYER_Y - 1,
                    18, 18, imageWidth, imageHeight);
        }
        drawArrow(g, x + 47, y + FLOW_CENTER_Y - 1);
        drawArrow(g, x + 115, y + FLOW_CENTER_Y - 1);
    }

    private void drawLabel(GuiGraphics g, Component text, int centerX, int y) {
        g.drawString(font, text, centerX - font.width(text) / 2, y, 0xFF493E51, false);
    }

    private void drawGauges(GuiGraphics g, int x, int y) {
        int width = GAUGE_WIDTH - 2;
        g.fill(x, y, x + GAUGE_WIDTH, y + GAUGE_HEIGHT, 0xFF665C70);
        g.fill(x + 1, y + 1, x + 1 + width, y + GAUGE_HEIGHT - 1, 0xFF322935);
        int energyWidth = Math.min(width, width * menu.getEnergyStored() / GameplayConfig.SEPARATOR_ENERGY.get());
        if (energyWidth > 0) {
            g.fillGradient(x + 1, y + 1, x + 1 + energyWidth, y + 6, 0xFFFF7777, 0xFFB51C32);
        }
        int progressWidth = width * progressTicks() / menu.getProcessDuration();
        if (progressWidth > 0) {
            g.fill(x + 1, y + 7, x + 1 + progressWidth, y + 9, 0xFFF5BF6D);
        }
    }

    private int progressTicks() {
        return Math.min(menu.getProcessTicks(), menu.getProcessDuration());
    }

    private static void drawTank(GuiGraphics g, int x, int y, int amount) {
        int right = x + TANK_WIDTH;
        int bottom = y + TANK_HEIGHT;
        g.fill(x, y, right, bottom, 0xFFF3EDF8);
        g.fill(x, y, right - 1, bottom - 1, 0xFF665C70);
        g.fill(x + 1, y + 1, right - 1, bottom - 1, 0xFF322935);
        int innerHeight = TANK_HEIGHT - 2;
        int fill = Math.min(innerHeight, amount * innerHeight / GameplayConfig.SEPARATOR_TANK.get());
        if (fill > 0) {
            g.fillGradient(x + 1, bottom - 1 - fill, right - 1, bottom - 1, 0xFFE5CCE9, 0xFF9D76B2);
        }
    }

    private static void drawArrow(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 9, y + 2, 0xFF46364E);
        g.fill(x + 8, y - 3, x + 10, y + 5, 0xFF46364E);
        g.fill(x + 10, y - 2, x + 12, y + 4, 0xFF46364E);
        g.fill(x + 12, y - 1, x + 14, y + 3, 0xFF46364E);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (isHovering(GAUGE_X, GAUGE_Y, GAUGE_WIDTH, GAUGE_HEIGHT, mouseX, mouseY)) {
            graphics.renderTooltip(font, List.of(
                    Component.translatable("gui.sniffercraft.milk_separator.energy",
                            menu.getEnergyStored(), GameplayConfig.SEPARATOR_ENERGY.get()),
                    Component.translatable("gui.sniffercraft.milk_separator.progress",
                            100 * progressTicks() / menu.getProcessDuration())),
                    Optional.empty(), mouseX, mouseY);
        } else if (isHovering(INPUT_TANK_X, TANK_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            int amount = menu.getInputAmount();
            Component volume = Component.translatable("gui.sniffercraft.milk_separator.tank",
                    amount, GameplayConfig.SEPARATOR_TANK.get());
            List<Component> tooltip = amount > 0
                    ? List.of(SnifferMilk.getFluidName(menu.getInputProduct()), volume)
                    : List.of(volume);
            graphics.renderTooltip(font, tooltip, Optional.empty(), mouseX, mouseY);
        } else if (isHovering(OUTPUT_TANK_X, TANK_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            int amount = menu.getOutputAmount();
            Component volume = Component.translatable("gui.sniffercraft.milk_separator.volume",
                    amount, GameplayConfig.SEPARATOR_TANK.get());
            List<Component> tooltip = amount > 0
                    ? List.of(SnifferMilk.getFluidName(menu.getOutputProduct()), volume)
                    : List.of(volume);
            graphics.renderTooltip(font, tooltip, Optional.empty(), mouseX, mouseY);
        }
    }
}
