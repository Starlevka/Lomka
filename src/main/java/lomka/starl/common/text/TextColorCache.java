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

import net.minecraft.network.chat.TextColor;

/** Lock-free 256-slot intern table and direct hex formatter for unnamed RGB {@link TextColor} instances. */
public final class TextColorCache {

    private static final int SIZE = 256;
    private static final int MASK = SIZE - 1;
    private static final TextColor[] TABLE = new TextColor[SIZE];
    private static final char[] HEX = "0123456789ABCDEF".toCharArray();

    private TextColorCache() {}

    public static TextColor get(int rgb24) {
        TextColor cached = TABLE[mix(rgb24) & MASK];
        return cached != null && cached.getValue() == rgb24 ? cached : null;
    }

    public static void put(int rgb24, TextColor color) {
        if (color != null) {
            TABLE[mix(rgb24) & MASK] = color;
        }
    }

    public static String formatHex(int rgb24) {
        char[] buf = new char[7];
        buf[0] = '#';
        buf[1] = HEX[(rgb24 >>> 20) & 0xF];
        buf[2] = HEX[(rgb24 >>> 16) & 0xF];
        buf[3] = HEX[(rgb24 >>> 12) & 0xF];
        buf[4] = HEX[(rgb24 >>> 8) & 0xF];
        buf[5] = HEX[(rgb24 >>> 4) & 0xF];
        buf[6] = HEX[rgb24 & 0xF];
        return new String(buf);
    }

    private static int mix(int x) {
        x ^= x >>> 16;
        x *= 0x45d9f3b;
        x ^= x >>> 16;
        return x;
    }
}
