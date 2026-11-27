package com.hexbooklink;

import com.mojang.datafixers.util.Pair;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import vazkii.patchouli.client.book.BookContents;
import vazkii.patchouli.client.book.BookEntry;
import vazkii.patchouli.client.book.BookPage;
import vazkii.patchouli.common.book.Book;
import vazkii.patchouli.common.book.BookRegistry;

/**
 * Finds the book page that describes a hovered stack.
 *
 * <p>Two answers are possible, in order of preference:
 *
 * <ol>
 *   <li>the stack holds a pattern iota and a book documents that pattern (its page {@code anchor} is the
 *       action id) - this is the Hex Casting case, and it wins because a written scroll is best described
 *       by the pattern it holds;</li>
 *   <li>the stack itself is documented by a book (Patchouli's own item-to-page mapping) - this keeps the
 *       Alt tooltip useful with Hex Casting absent.</li>
 * </ol>
 *
 * <p>Locked content is skipped, the same way Patchouli's own lookup does it ({@code TooltipHandler}:
 * {@code !entry.isLocked()}): an entry the player has not unlocked is not previewed, and the tooltip simply
 * stays the ordinary item tooltip.
 */
public final class PageFinder {
    /** A concrete page: which book, which entry, and its index inside that entry. */
    public record ResolvedPage(Book book, BookEntry entry, int pageIndex) {
    }

    private PageFinder() {
    }

    public static ResolvedPage find(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        ResourceLocation action = HexBridge.actionOf(stack);
        if (action != null) {
            ResolvedPage byPattern = byAnchor(action.toString());
            if (byPattern != null) {
                return byPattern;
            }
        }
        return byItem(stack);
    }

    private static ResolvedPage byAnchor(String anchor) {
        for (Book book : BookRegistry.INSTANCE.books.values()) {
            BookContents contents = book.getContents();
            if (contents == null || contents.isErrored()) {
                continue;
            }
            for (BookEntry entry : contents.entries.values()) {
                if (isLocked(entry)) {
                    continue;
                }
                try {
                    int page = entry.getPageFromAnchor(anchor);
                    if (page >= 0) {
                        return new ResolvedPage(book, entry, page);
                    }
                } catch (RuntimeException | LinkageError ignored) {
                    // A book that is still building its pages cannot answer yet.
                }
            }
        }
        return null;
    }

    private static ResolvedPage byItem(ItemStack stack) {
        for (Book book : BookRegistry.INSTANCE.books.values()) {
            BookContents contents = book.getContents();
            if (contents == null || contents.isErrored()) {
                continue;
            }
            try {
                Pair<BookEntry, Integer> mapped = contents.getEntryForStack(stack);
                if (mapped == null) {
                    continue;
                }
                BookEntry entry = mapped.getFirst();
                if (isLocked(entry)) {
                    continue;
                }
                // Patchouli maps items to a spread; a tooltip shows one page, the left one of that spread.
                int pageIndex = Math.max(0, mapped.getSecond() * 2);
                List<BookPage> pages = entry.getPages();
                if (pageIndex >= pages.size() || !pages.get(pageIndex).isPageUnlocked()) {
                    // The page documenting this item is still advancement-locked: show nothing.
                    continue;
                }
                return new ResolvedPage(book, entry, pageIndex);
            } catch (RuntimeException | LinkageError ignored) {
                // Same as above; just try the next book.
            }
        }
        return null;
    }

    private static boolean isLocked(BookEntry entry) {
        try {
            return entry.isLocked();
        } catch (RuntimeException | LinkageError ignored) {
            return true;
        }
    }
}
