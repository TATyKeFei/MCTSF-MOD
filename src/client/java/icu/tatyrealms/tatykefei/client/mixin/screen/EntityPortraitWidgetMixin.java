package icu.tatyrealms.tatykefei.client.mixin.screen;

import icu.tatyrealms.tatykefei.client.TSFClient;
import icu.tatyrealms.tatykefei.body.BodyManager;
import icu.tatyrealms.tatykefei.state.Form;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(EntityPortraitWidget.class)
public abstract class EntityPortraitWidgetMixin {
    @ModifyVariable(method = "extractEntityInInventoryFollowsMouse(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIFFLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"), argsOnly = true)
    private static Entity tsf$slimePreview(Entity entity) {
        return entity instanceof AbstractClientPlayer player && BodyManager.form(player) == Form.SLIME
                && !TSFClient.latex(player.getUUID())
                ? TSFClient.slime(player) : entity;
    }
}
