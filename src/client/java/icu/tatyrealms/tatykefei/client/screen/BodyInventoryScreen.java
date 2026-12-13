package icu.tatyrealms.tatykefei.client.screen;

import icu.tatyrealms.tatykefei.body.BodyInventoryMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public final class BodyInventoryScreen extends AbstractContainerScreen<BodyInventoryMenu> {
    private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");

    public BodyInventoryScreen(BodyInventoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 204);
        inventoryLabelY = 110;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0, 0, imageWidth, 107, 256, 256);
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos + 107, 0, 126, imageWidth, 96, 256, 256);
        graphics.fill(leftPos + 97, topPos + 17, leftPos + 169, topPos + 35, 0xFFC6C6C6);
    }
}
