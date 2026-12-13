package icu.tatyrealms.tatykefei.client.screen;

import icu.tatyrealms.tatykefei.client.observer.ObserverView;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;

public final class ObserverInventoryScreen extends AbstractContainerScreen<InventoryMenu> {
    private final AbstractClientPlayer target;

    public ObserverInventoryScreen(AbstractClientPlayer target) {
        super(target.inventoryMenu, target.getInventory(), Component.translatable("container.crafting"));
        this.target = target;
        titleLabelX = 97;
    }

    @Override
    public void containerTick() {
        AbstractClientPlayer current = ObserverView.target();
        if (current == null) {
            onClose();
        } else if (current != target) {
            minecraft.gui.setScreen(new ObserverInventoryScreen(current));
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        extractContents(graphics);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        extractTransparentBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, INVENTORY_LOCATION, leftPos, topPos, 0, 0,
                imageWidth, imageHeight, 256, 256);
        EntityPortraitWidget.extractEntityInInventoryFollowsMouse(graphics, leftPos + 26, topPos + 8, leftPos + 75, topPos + 78,
                30, 0.0625F, target);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(font, title, titleLabelX, titleLabelY, 0xFF404040, false);
    }

    @Override
    protected void slotClicked(SlotWidget slot, int slotId, int button, ContainerInput input) {
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_ESCAPE || minecraft.options.keyInventory.matches(event)) {
            onClose();
        }
        return true;
    }

    @Override
    public void removed() {
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(null);
    }
}
