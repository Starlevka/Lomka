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

package lomka.starl.common.render.culling;

import java.util.BitSet;

/** Reusable scratch queue and flood-fill bitmask helper for chunk visibility culling. */
public final class VisGraphFloodFill {

    public static final ThreadLocal<int[]> SCRATCH_QUEUE = new ThreadLocal<int[]>() {
        @Override
        protected int[] initialValue() {
            return new int[4096];
        }
    };

    public static final long ALL_21_PAIRS =
        (0x3FL << 0) | (0x1FL << 7) | (0x0FL << 14) | (0x07L << 21) | (0x03L << 28) | (0x01L << 35);

    private VisGraphFloodFill() {}

    public static int floodFillMask(BitSet bitSet, int startIndex, int[] queue) {
        int head = 0;
        int tail = 0;
        bitSet.set(startIndex);
        queue[tail++] = startIndex;

        int mask = 0;
        while (head < tail) {
            int pos = queue[head++];
            int x = pos & 15;
            int y = (pos >> 8) & 15;
            int z = (pos >> 4) & 15;

            if (x == 0) {
                mask |= 1 << 4; // WEST
            } else if (x == 15) {
                mask |= 1 << 5; // EAST
            }
            if (y == 0) {
                mask |= 1; // DOWN
            } else if (y == 15) {
                mask |= 1 << 1; // UP
            }
            if (z == 0) {
                mask |= 1 << 2; // NORTH
            } else if (z == 15) {
                mask |= 1 << 3; // SOUTH
            }

            if (y > 0) {
                int n = pos - 256;
                if (!bitSet.get(n)) {
                    bitSet.set(n);
                    queue[tail++] = n;
                }
            }
            if (y < 15) {
                int n = pos + 256;
                if (!bitSet.get(n)) {
                    bitSet.set(n);
                    queue[tail++] = n;
                }
            }
            if (z > 0) {
                int n = pos - 16;
                if (!bitSet.get(n)) {
                    bitSet.set(n);
                    queue[tail++] = n;
                }
            }
            if (z < 15) {
                int n = pos + 16;
                if (!bitSet.get(n)) {
                    bitSet.set(n);
                    queue[tail++] = n;
                }
            }
            if (x > 0) {
                int n = pos - 1;
                if (!bitSet.get(n)) {
                    bitSet.set(n);
                    queue[tail++] = n;
                }
            }
            if (x < 15) {
                int n = pos + 1;
                if (!bitSet.get(n)) {
                    bitSet.set(n);
                    queue[tail++] = n;
                }
            }
        }

        return mask;
    }
}
