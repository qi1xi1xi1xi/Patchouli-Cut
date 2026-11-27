package com.hexbooklink.mixin;

import com.hexbooklink.AnchorLookup;
import com.mojang.datafixers.util.Pair;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vazkii.patchouli.client.book.BookContents;
import vazkii.patchouli.client.book.BookEntry;

/**
 * Redirects the page Patchouli's Ctrl lookup resolves for a pattern-bearing stack.
 *
 * <p>Patchouli's {@code TooltipHandler} asks {@code BookContents#getEntryForStack} which page documents the
 * hovered stack and charges a ring while Ctrl is held before opening it. The stack created for a pattern
 * shown in chat is a written scroll, whose entry is the generic scroll item entry; returning the pattern's
 * own page instead keeps the rest of Patchouli's behaviour (icon, charge ring, book opening) untouched.
 *
 * <p>This always answers the same way, whether Alt is down or not: answering "no page" while Alt is held
 * would also break the preview tooltip, which uses the same lookup to describe plain items. Blocking the
 * Alt+Ctrl combination is handled in {@code TooltipChargeMixin} instead.
 */
@Mixin(BookContents.class)
public abstract class BookContentsMixin {
    @Inject(method = "getEntryForStack", at = @At("HEAD"), cancellable = true, remap = false)
    private void hexbooklink$patternPage(ItemStack stack, CallbackInfoReturnable<Pair<BookEntry, Integer>> cir) {
        Pair<BookEntry, Integer> page = AnchorLookup.forPattern((BookContents) (Object) this, stack);
        if (page != null) {
            cir.setReturnValue(page);
        }
    }
}
