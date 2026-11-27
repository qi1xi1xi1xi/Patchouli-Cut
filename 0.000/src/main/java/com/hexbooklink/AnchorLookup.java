package com.hexbooklink;

import com.mojang.datafixers.util.Pair;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import vazkii.patchouli.client.book.BookContents;
import vazkii.patchouli.client.book.BookEntry;

/**
 * The pattern half of Patchouli's "which page documents this item?" question, for the Ctrl lookup.
 *
 * <p>Patchouli asks this once per hovered stack; a stack that holds a pattern iota is better described by
 * the pattern's own page than by the item's entry, so this returns that page. A {@code null} answer keeps
 * Patchouli's own behaviour.
 */
public final class AnchorLookup {
    private AnchorLookup() {
    }

    /** The (entry, spread) documenting {@code stack}'s pattern, or {@code null} when there is none. */
    public static Pair<BookEntry, Integer> forPattern(BookContents contents, ItemStack stack) {
        ResourceLocation action = HexBridge.actionOf(stack);
        if (action == null) {
            return null;
        }
        String anchor = action.toString();
        for (Map.Entry<ResourceLocation, BookEntry> candidate : contents.entries.entrySet()) {
            BookEntry entry = candidate.getValue();
            boolean locked;
            try {
                locked = entry.isLocked();
            } catch (RuntimeException | LinkageError ignored) {
                locked = true;
            }
            if (locked) {
                // Patchouli itself ignores locked entries for the lookup; do the same for the pattern page.
                continue;
            }
            int page = entry.getPageFromAnchor(anchor);
            if (page >= 0) {
                // Patchouli's tooltip handler multiplies the spread it gets back by two.
                return Pair.of(entry, page / 2);
            }
        }
        return null;
    }
}
