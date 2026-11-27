package com.hexbooklink;

import com.mojang.datafixers.util.Either;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import vazkii.patchouli.client.book.gui.GuiBook;

/**
 * Turns the item tooltip into a book page while Alt is held.
 *
 * <p>{@link PageFinder} answers "which page describes this stack?"; when it has an answer the stack's own
 * tooltip is dropped (that is what removes Hex Casting's pattern preview from the hover) and replaced by
 * one {@link PageTooltip} image element. Tooltips are rebuilt every frame from the gathered elements, so
 * this only has to describe the page, not draw it.
 */
@Mod.EventBusSubscriber(modid = HexBookLink.MODID, value = Dist.CLIENT)
public final class PageTooltipListener {
    /**
     * Dev aid: {@code -Dhexbooklink.test.always=true} shows the page tooltip without holding Alt, so the
     * rendering can be checked with a mouse only.
     */
    private static final boolean ALWAYS = Boolean.getBoolean("hexbooklink.test.always");

    private PageTooltipListener() {
    }

    @SubscribeEvent
    public static void onGatherComponents(RenderTooltipEvent.GatherComponents event) {
        // While a book is open Patchouli is already drawing those very BookPage objects; rendering the same
        // page here would re-lay it out under the book and corrupt what it shows.
        if (Minecraft.getInstance().screen instanceof GuiBook) {
            return;
        }
        if (!ALWAYS && !Screen.hasAltDown()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        PageFinder.ResolvedPage page;
        try {
            page = PageFinder.find(stack);
        } catch (RuntimeException | LinkageError ex) {
            return;
        }
        if (page == null) {
            return;
        }
        try {
            event.getTooltipElements().clear();
            event.getTooltipElements().add(Either.right(
                    new PageTooltip(page.book().id, page.entry().getId(), page.pageIndex())));
        } catch (UnsupportedOperationException ex) {
            // Some other mod handed us a read-only element list; leave its tooltip as it is.
        }
    }
}
