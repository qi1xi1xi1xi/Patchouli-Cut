package com.hexbooklink.mixin;

import com.hexbooklink.LookupCharge;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vazkii.patchouli.client.handler.TooltipHandler;

/**
 * Blocks Patchouli's Ctrl-hold lookup while Alt is held.
 *
 * <p>The lookup accumulates its charge at the start of the tooltip pass and opens the book when the timer
 * passes the configured delay. Resetting that timer on every tooltip pass while Alt is down means the ring
 * never fills, so Alt+Ctrl shows the preview and never opens the book - the two features cannot fight over
 * the book's page objects.
 *
 * <p>Doing it here (instead of answering "no page" in {@code BookContents#getEntryForStack}) keeps the page
 * lookup intact for the preview tooltip, which relies on it for ordinary items.
 */
@Mixin(TooltipHandler.class)
public abstract class TooltipChargeMixin {
    @Inject(method = "onTooltip", at = @At("HEAD"), remap = false, require = 0)
    private static void hexbooklink$holdOffLookup(GuiGraphics graphics, ItemStack stack, int mouseX, int mouseY,
                                                  CallbackInfo ci) {
        if (Screen.hasAltDown()) {
            LookupCharge.holdOff();
        }
    }
}
