/*
 * This file is part of Lomka (https://github.com/Starlevka/Lomka)
 * Copyright (C) 2026 Starlev (a.k.a. Starlevka) and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, version 3 of the License only.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package lomka.starl.common.text;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Style;

/** Recursion-safe canonical {@link Style} lookup tables for {@link ChatFormatting} codes. */
public final class StyleTable {

    private static volatile Style[] legacyFromEmpty;
    private static volatile Style[] formatFromEmpty;
    private static volatile boolean initializing;

    private StyleTable() {}

    public static boolean isColor(ChatFormatting formatting) {
        return formatting != ChatFormatting.OBFUSCATED
            && formatting != ChatFormatting.BOLD
            && formatting != ChatFormatting.STRIKETHROUGH
            && formatting != ChatFormatting.UNDERLINE
            && formatting != ChatFormatting.ITALIC
            && formatting != ChatFormatting.RESET;
    }

    public static Style getLegacyFromEmpty(ChatFormatting formatting) {
        Style[] table = legacyFromEmpty;
        if (table == null) {
            table = initLegacy();
            if (table == null) {
                return null;
            }
        }
        int ord = formatting.ordinal();
        return ord >= 0 && ord < table.length ? table[ord] : null;
    }

    public static Style getFormatFromEmpty(ChatFormatting formatting) {
        Style[] table = formatFromEmpty;
        if (table == null) {
            table = initFormat();
            if (table == null) {
                return null;
            }
        }
        int ord = formatting.ordinal();
        return ord >= 0 && ord < table.length ? table[ord] : null;
    }

    private static Style[] initLegacy() {
        if (initializing || Style.EMPTY == null) {
            return null;
        }
        ensureInit();
        return legacyFromEmpty;
    }

    private static Style[] initFormat() {
        if (initializing || Style.EMPTY == null) {
            return null;
        }
        ensureInit();
        return formatFromEmpty;
    }

    private static synchronized void ensureInit() {
        if (legacyFromEmpty != null || initializing) {
            return;
        }
        Style empty = Style.EMPTY;
        if (empty == null) {
            return;
        }
        initializing = true;
        try {
            ChatFormatting[] values = ChatFormatting.values();
            Style[] legacy = new Style[values.length];
            Style[] format = new Style[values.length];
            for (int i = 0; i < values.length; i++) {
                ChatFormatting cf = values[i];
                legacy[i] = empty.applyLegacyFormat(cf);
                format[i] = empty.applyFormat(cf);
            }
            formatFromEmpty = format;
            legacyFromEmpty = legacy;
        } finally {
            initializing = false;
        }
    }
}
