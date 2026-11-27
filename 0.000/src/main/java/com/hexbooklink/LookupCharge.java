package com.hexbooklink;

import java.lang.reflect.Field;
import vazkii.patchouli.client.handler.TooltipHandler;

/**
 * Keeps Patchouli's lexicon lookup from charging while Alt is held.
 *
 * <p>Patchouli accumulates a private static {@code lexiconLookupTime} every frame the lookup key is held and
 * opens the book once it passes the configured delay. Zeroing that accumulator while Alt is held means the
 * ring never fills and the book never opens, without touching the page lookup the preview tooltip needs.
 */
public final class LookupCharge {
    private static Field field;
    private static boolean resolved;

    private LookupCharge() {
    }

    public static void holdOff() {
        if (!resolved) {
            resolved = true;
            try {
                field = TooltipHandler.class.getDeclaredField("lexiconLookupTime");
                field.setAccessible(true);
            } catch (ReflectiveOperationException | RuntimeException ex) {
                field = null;
            }
        }
        if (field == null) {
            return;
        }
        try {
            field.setFloat(null, 0.0f);
        } catch (IllegalAccessException | RuntimeException ignored) {
            field = null;
        }
    }
}
