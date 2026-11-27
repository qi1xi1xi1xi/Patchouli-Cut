package com.hexbooklink;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import vazkii.patchouli.client.book.gui.GuiBook;
import vazkii.patchouli.common.book.Book;
import vazkii.patchouli.common.book.BookRegistry;

/**
 * Draws a book page as a tooltip-sized picture.
 *
 * <p>The tooltip allocates one page area plus a paper border; the page is painted into it by
 * {@link PageView}, so the result looks like the book page pasted onto the cursor, without opening the
 * book. Text, wrapped paragraphs, pattern glyphs and the page's own title all come from Patchouli's page
 * object, so the content matches the book exactly.
 */
public final class PageTooltipComponent implements ClientTooltipComponent {
    private static final int PADDING = 8;
    /** Room above the page origin: recipe pages draw their recipe title 6px above it. */
    private static final int TOP_MARGIN = 14;
    private static final int PAPER = 0xFFF4EBD8;
    private static final int PAPER_BORDER = 0xFF7A5C3A;
    private static final int MISSING = 0xFF9A3B3B;

    private final PageTooltip tooltip;
    private PageView view;

    public PageTooltipComponent(PageTooltip tooltip) {
        this.tooltip = tooltip;
    }

    @Override
    public int getHeight() {
        return TOP_MARGIN + GuiBook.PAGE_HEIGHT + PADDING;
    }

    @Override
    public int getWidth(Font font) {
        return GuiBook.PAGE_WIDTH + PADDING * 2;
    }

    @Override
    public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
        int width = getWidth(font);
        int height = getHeight();
        graphics.fill(x, y, x + width, y + height, PAPER);
        graphics.renderOutline(x, y, width, height, PAPER_BORDER);

        PageView page = view();
        if (page == null || page.failed()) {
            graphics.drawString(font, Component.translatable("hexbooklink.page.missing"),
                    x + PADDING, y + TOP_MARGIN, MISSING, false);
            return;
        }
        page.render(graphics, x + PADDING, y + TOP_MARGIN);
    }

    private PageView view() {
        if (this.view == null) {
            try {
                Book book = BookRegistry.INSTANCE.books.get(this.tooltip.bookId());
                if (book == null || book.getContents() == null) {
                    return null;
                }
                var entry = book.getContents().entries.get(this.tooltip.entryId());
                if (entry == null) {
                    return null;
                }
                this.view = PageView.of(book, entry, this.tooltip.pageIndex());
            } catch (RuntimeException | LinkageError ex) {
                return null;
            }
        }
        return this.view;
    }
}
