package cn.yhnsoft.sniffercraft.alchemy;

import cn.yhnsoft.sniffercraft.GameplayConfig;
import cn.yhnsoft.sniffercraft.SnifferCraft;
import cn.yhnsoft.sniffercraft.SnifferMilk;
import cn.yhnsoft.sniffercraft.sniffer.SnifferProducts;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = SnifferCraft.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AlchemyTableScreen extends AbstractContainerScreen<AlchemyTableMenu> {
    private static final ResourceLocation FRAME = ResourceLocation.fromNamespaceAndPath(
            SnifferCraft.MODID, "textures/gui/sniffer_incubator.png");
    private static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath(
            SnifferCraft.MODID, "textures/gui/alchemy_table_icon.png");
    private static final String GUI = "gui.sniffercraft.alchemy_table.";
    private static final int TANK_Y = AlchemyTableMenu.TOP_SLOT_Y;
    private static final int TANK_WIDTH = 9;
    private static final int TANK_HEIGHT = 48;
    private static final int TANK_OFFSET = 12;
    private Button craftButton;

    private AlchemyTableScreen(AlchemyTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = AlchemyTableMenu.WIDTH;
        imageHeight = AlchemyTableMenu.HEIGHT;
        inventoryLabelY = 91;
    }

    @SubscribeEvent
    public static void registerScreen(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(AlchemyTable.MENU.get(), AlchemyTableScreen::new));
    }

    @Override
    protected void init() {
        super.init();
        craftButton = addRenderableWidget(Button.builder(Component.translatable(GUI + "craft"), button ->
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, AlchemyTableMenu.CRAFT_BUTTON))
                .bounds(leftPos + 111, topPos + 84, 58, 17)
                .build());
        updateCraftButton();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateCraftButton();
    }

    private void updateCraftButton() {
        craftButton.active = GameplayConfig.ALCHEMY_ENABLED.get() && GameplayConfig.ALCHEMY_BUTTON.get();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(FRAME, leftPos, topPos, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);
        graphics.blit(FRAME, leftPos + 6, topPos + 19, 164, 63, 6, 19, 1, 1, imageWidth, imageHeight);
        graphics.blit(ICON, leftPos + 68, topPos + 85, 0, 0, 16, 16, 16, 16);
        drawSlot(graphics, AlchemyTableMenu.CATALYST_SLOT_X, AlchemyTableMenu.CATALYST_SLOT_Y);

        for (int tank = 0; tank < AlchemyRecipe.SIZE; tank++) {
            int x = AlchemyTableMenu.FIRST_SLOT_X + tank * AlchemyTableMenu.INPUT_STEP;
            String side = AlchemyTableBlockEntity.INPUT_SIDES[tank].getName();
            drawLabel(graphics, GUI + "side_short." + side, x + 2);
            int dye = SnifferProducts.dyeIndex(menu.inputProduct(tank));
            drawTank(graphics, x - TANK_OFFSET, menu.inputAmount(tank), dyeColor(dye));
            drawSlotPair(graphics, x);
        }
        drawLabel(graphics, GUI + "output", AlchemyTableMenu.OUTPUT_SLOT_X + 2);
        drawTank(graphics, AlchemyTableMenu.OUTPUT_SLOT_X - TANK_OFFSET, menu.outputAmount(), 0xFFB595C3);
        drawSlotPair(graphics, AlchemyTableMenu.OUTPUT_SLOT_X);
    }

    private void drawLabel(GuiGraphics graphics, String key, int x) {
        Component name = Component.translatable(key);
        graphics.drawString(font, name, leftPos + x - font.width(name) / 2, topPos + 21, 0xFF493E51, false);
    }

    private void drawSlotPair(GuiGraphics graphics, int x) {
        drawSlot(graphics, x, AlchemyTableMenu.TOP_SLOT_Y);
        drawSlot(graphics, x, AlchemyTableMenu.BOTTOM_SLOT_Y);
    }

    private void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.blit(FRAME, leftPos + x - 1, topPos + y - 1, 7, 102, 18, 18, imageWidth, imageHeight);
    }

    private void drawTank(GuiGraphics graphics, int x, int amount, int color) {
        int left = leftPos + x;
        int top = topPos + TANK_Y;
        int bottom = top + TANK_HEIGHT;
        graphics.fill(left, top, left + TANK_WIDTH, bottom, 0xFFF3EDF8);
        graphics.fill(left, top, left + TANK_WIDTH - 1, bottom - 1, 0xFF665C70);
        graphics.fill(left + 1, top + 1, left + TANK_WIDTH - 1, bottom - 1, 0xFF322935);
        if (amount > 0) {
            int capacity = GameplayConfig.ALCHEMY_TANK.get();
            int height = (Math.min(amount, capacity) * (TANK_HEIGHT - 2) + capacity - 1) / capacity;
            graphics.fill(left + 1, bottom - 1 - height, left + TANK_WIDTH - 1, bottom - 1, color);
        }
    }

    private static int dyeColor(int dye) {
        if (dye < 0 || dye >= SnifferProducts.dyeCount()) return 0xFFB595C3;
        float[] rgb = DyeColor.byId(dye).getTextureDiffuseColors();
        return 0xFF000000 | Math.round(rgb[0] * 255) << 16
                | Math.round(rgb[1] * 255) << 8 | Math.round(rgb[2] * 255);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);

        for (int tank = 0; tank < AlchemyRecipe.SIZE; tank++) {
            int x = AlchemyTableMenu.FIRST_SLOT_X + tank * AlchemyTableMenu.INPUT_STEP - TANK_OFFSET;
            if (isHovering(x, TANK_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
                String side = AlchemyTableBlockEntity.INPUT_SIDES[tank].getName();
                List<Component> tooltip = new ArrayList<>();
                tooltip.add(Component.translatable(GUI + "side." + side));
                if (menu.inputAmount(tank) > 0) {
                    tooltip.add(SnifferMilk.getFluidName(menu.inputProduct(tank)));
                }
                tooltip.add(volume(menu.inputAmount(tank)));
                graphics.renderTooltip(font, tooltip, Optional.empty(), mouseX, mouseY);
                return;
            }
        }
        int outputX = AlchemyTableMenu.OUTPUT_SLOT_X;
        if (isHovering(outputX - TANK_OFFSET, TANK_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            int amount = menu.outputAmount();
            List<Component> tooltip = new ArrayList<>();
            if (amount > 0) {
                AlchemyFeedback feedback = menu.outputFeedback();
                if (feedback == null) {
                    tooltip.add(SnifferMilk.getFluidName(menu.outputProduct()));
                } else {
                    tooltip.add(SnifferMilk.strangeMilkName());
                    tooltip.add(feedback.description());
                }
            }
            tooltip.add(volume(amount));
            graphics.renderTooltip(font, tooltip, Optional.empty(), mouseX, mouseY);
        } else if (menu.getSlot(AlchemyTableBlockEntity.OUTPUT_SLOT).getItem().isEmpty()
                && isHovering(outputX, AlchemyTableMenu.OUTPUT_SLOT_Y, 16, 16, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable(GUI + "collect"), mouseX, mouseY);
        } else if (menu.getSlot(AlchemyTableBlockEntity.EMPTY_BUCKET_SLOT).getItem().isEmpty()
                && isHovering(outputX, AlchemyTableMenu.EMPTY_BUCKET_SLOT_Y, 16, 16, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable(GUI + "bucket"), mouseX, mouseY);
        } else if (menu.getSlot(AlchemyTableBlockEntity.CATALYST_SLOT).getItem().isEmpty()
                && isHovering(AlchemyTableMenu.CATALYST_SLOT_X, AlchemyTableMenu.CATALYST_SLOT_Y,
                        16, 16, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable(GUI + "catalyst"), mouseX, mouseY);
        }
    }

    private static Component volume(int amount) {
        return Component.translatable(GUI + "volume", amount, GameplayConfig.ALCHEMY_TANK.get());
    }
}
