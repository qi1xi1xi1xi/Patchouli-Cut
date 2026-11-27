package com.hexbooklink;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import vazkii.patchouli.client.book.BookContents;
import vazkii.patchouli.client.book.BookEntry;
import vazkii.patchouli.client.book.BookPage;
import vazkii.patchouli.client.book.gui.GuiBook;
import vazkii.patchouli.client.book.gui.GuiBookEntry;
import vazkii.patchouli.common.book.Book;

/**
 * One prepared book page, ready to be drawn anywhere.
 *
 * <p>Patchouli lays a page out in {@link BookPage#onDisplayed}, which needs a {@code GuiBookEntry} parent
 * for the book's font and for the page's own buttons. A plain {@link GuiBookEntry} is used for that, with
 * the two protected {@code Screen} fields it needs filled in: the screen's {@code Minecraft} and
 * {@code Font} are found by type rather than by name, so this keeps working whatever the runtime naming
 * is.
 *
 * <p>Prepared pages are cached per loaded {@link BookContents}, so hovering a stack does not rebuild the
 * page's text layout every frame; a book reload replaces the BookContents instance and therefore the cache.
 */
final class PageView {
    private static final int MAX_ENTRIES_PER_BOOK = 32;
    /** Slack around the page area so a glyph or shadow drawn just outside it is not clipped. */
    private static final int BLEED = 4;
    /** Extra room above the page origin for pages that draw a heading above it (recipe pages: -6). */
    private static final int BLEED_TOP = 12;
    private static final Map<BookContents, Map<String, PageView>> CACHE = new WeakHashMap<>();

    private static Field minecraftField;
    private static Field fontField;
    private static boolean fieldsResolved;

    private final BookPage page;
    private final GuiBookEntry parent;
    /** Set when the page threw while rendering; the caller then shows the fallback line instead. */
    private boolean failed;

    private PageView(BookPage page, GuiBookEntry parent) {
        this.page = page;
        this.parent = parent;
    }

    static PageView of(Book book, BookEntry entry, int pageIndex) {
        BookContents contents = book.getContents();
        if (contents == null) {
            return null;
        }
        Map<String, PageView> perBook = CACHE.computeIfAbsent(contents, ignored -> new LinkedHashMap<>() {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, PageView> eldest) {
                return size() > MAX_ENTRIES_PER_BOOK;
            }
        });
        String key = entry.getId() + "#" + pageIndex;
        PageView cached = perBook.get(key);
        if (cached != null) {
            return cached;
        }
        PageView created = prepare(book, entry, pageIndex);
        if (created == null) {
            return null;
        }
        perBook.put(key, created);
        return created;
    }

    private static PageView prepare(Book book, BookEntry entry, int pageIndex) {
        if (pageIndex < 0 || pageIndex >= entry.getPages().size()) {
            return null;
        }
        BookPage page = entry.getPages().get(pageIndex);
        GuiBookEntry parent = new GuiBookEntry(book, entry, pageIndex / 2);
        if (!prepareParent(parent)) {
            return null;
        }
        try {
            // The parent supplies the font/book/entry; the page itself draws in page-local coordinates, so
            // its own left/top origin plays no part in where the content ends up.
            page.onDisplayed(parent, 0, 0);
        } catch (RuntimeException | LinkageError ex) {
            return null;
        }
        return new PageView(page, parent);
    }

    /** Fills the screen state a page reads: its Minecraft, its font, and a zeroed book origin. */
    private static boolean prepareParent(GuiBookEntry parent) {
        Minecraft minecraft = Minecraft.getInstance();
        resolveFields();
        if (minecraftField == null || fontField == null) {
            return false;
        }
        try {
            minecraftField.set(parent, minecraft);
            fontField.set(parent, minecraft.font);
        } catch (IllegalAccessException | RuntimeException ex) {
            return false;
        }
        parent.bookLeft = 0;
        parent.bookTop = 0;
        return true;
    }

    private static void resolveFields() {
        if (fieldsResolved) {
            return;
        }
        fieldsResolved = true;
        minecraftField = fieldOfType(Screen.class, Minecraft.class);
        fontField = fieldOfType(Screen.class, Font.class);
    }

    /** The first field of {@code type} declared anywhere in {@code from}'s hierarchy, made writable. */
    private static Field fieldOfType(Class<?> from, Class<?> type) {
        for (Class<?> cursor = from; cursor != null && cursor != Object.class; cursor = cursor.getSuperclass()) {
            for (Field field : cursor.getDeclaredFields()) {
                if (field.getType() == type) {
                    try {
                        field.setAccessible(true);
                    } catch (RuntimeException ex) {
                        return null;
                    }
                    return field;
                }
            }
        }
        return null;
    }

    boolean failed() {
        return this.failed;
    }

    /** Draws the page with its top-left corner at {@code (x, y)}, clipped to one page area. */
    void render(GuiGraphics graphics, int x, int y) {
        if (this.failed) {
            return;
        }
        // Patchouli hands the same BookPage objects to the book screen, which re-lays them out with the
        // book's own parent and page offsets. Take the page back when that happened.
        if (this.page.parent != this.parent) {
            try {
                this.page.onDisplayed(this.parent, 0, 0);
            } catch (RuntimeException | LinkageError ex) {
                this.failed = true;
                return;
            }
        }
        graphics.pose().pushPose();
        // Page content is drawn in page-local coordinates; the book only offsets the pose by left/top.
        graphics.pose().translate(x, y, 0.0f);
        // Bleed: some pages draw a glyph or shadow pixel or two outside their own page box, and recipe
        // pages put the recipe title 6px above the page origin.
        graphics.enableScissor(x - BLEED, y - BLEED_TOP,
                x + GuiBook.PAGE_WIDTH + BLEED, y + GuiBook.PAGE_HEIGHT + BLEED);
        try {
            this.page.render(graphics, -10000, -10000, 0.0f);
        } catch (RuntimeException | LinkageError ex) {
            this.failed = true;
        } finally {
            graphics.disableScissor();
            graphics.pose().popPose();
        }
    }
}
