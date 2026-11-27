package com.hexbooklink.mixin;

import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import vazkii.patchouli.client.handler.TooltipHandler;

/**
 * Adds "| Alt" to Patchouli's lexicon-lookup hint next to the tooltip.
 *
 * <p>Patchouli draws a small badge with the quick-lookup key (Ctrl, or Shift/Cmd when configured) beside the
 * item tooltip. This addon answers a second key on the same hover, so the badge names both.
 */
@Mixin(TooltipHandler.class)
public abstract class LookupHintMixin {
    @ModifyArg(
            method = "onTooltip",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;m_280614_(Lnet/minecraft/client/gui/Font;"
                            + "Lnet/minecraft/network/chat/Component;IIIZ)I"),
            index = 1,
            remap = false,
            require = 0)
    private static Component hexbooklink$addAltHint(Component key) {
        return Component.literal(key.getString() + " | Alt").withStyle(key.getStyle());
    }
}
