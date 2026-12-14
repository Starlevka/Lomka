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

package lomka.starl.mixins.render.culling.graph;

import java.util.BitSet;
import net.minecraft.client.renderer.chunk.VisGraph;
import net.minecraft.client.renderer.chunk.VisibilitySet;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(VisGraph.class)
public abstract class VisGraphM {

    @Shadow @Final private static Direction[] DIRECTIONS;
    @Shadow @Final private static int[] INDEX_OF_EDGES;
    @Shadow @Final private BitSet bitSet;

    @Shadow private int empty;

    @Unique private static final ThreadLocal<short[]> lomka$SCRATCH_QUEUE = ThreadLocal.withInitial(() -> new short[4096]);
    @Unique private static final long lomka$ALL_21_PAIRS = (0x3FL << 0) | (0x1FL << 7) | (0x0FL << 14) | (0x07L << 21) | (0x03L << 28) | (0x01L << 35);

    /**
     * @author Starlev
     * @reason Uses a reusable primitive ring queue and bitmasks for visibility flood-fill.
     */
    @Overwrite
    public VisibilitySet resolve() {
        VisibilitySet visibilitySet = new VisibilitySet();
        if (4096 - this.empty < 256) {
            visibilitySet.setAll(true);
        } else if (this.empty == 0) {
            visibilitySet.setAll(false);
        } else {
            short[] queue = lomka$SCRATCH_QUEUE.get();
            long appliedPairs = 0L;
            for (int i : INDEX_OF_EDGES) {
                if (!this.bitSet.get(i)) {
                    int mask = lomka$floodFillMask(this.bitSet, i, queue);
                    if (mask == 0x3F) {
                        visibilitySet.setAll(true);
                        return visibilitySet;
                    }
                    for (int m1 = mask; m1 != 0; m1 &= m1 - 1) {
                        int o1 = Integer.numberOfTrailingZeros(m1);
                        Direction d1 = DIRECTIONS[o1];
                        int row = o1 * 6;
                        for (int m2 = m1; m2 != 0; m2 &= m2 - 1) {
                            int o2 = Integer.numberOfTrailingZeros(m2);
                            long pairBit = 1L << (row + o2);
                            if ((appliedPairs & pairBit) == 0L) {
                                appliedPairs |= pairBit;
                                visibilitySet.set(d1, DIRECTIONS[o2], true);
                            }
                        }
                    }
                    if (appliedPairs == lomka$ALL_21_PAIRS) {
                        return visibilitySet;
                    }
                }
            }
        }
        return visibilitySet;
    }

    @Unique
    private static int lomka$floodFillMask(BitSet bitSet, int startIdx, short[] queue) {
        int mask = 0;
        int head = 0;
        int tail = 0;
        bitSet.set(startIdx);
        queue[tail++] = (short) startIdx;

        while (head < tail) {
            int idx = queue[head++] & 0xFFFF;

            int x = idx & 0x00F;
            if (x == 0) {
                mask |= 1 << 4; // WEST
                int east = idx + 1;
                if (!bitSet.get(east)) {
                    bitSet.set(east);
                    queue[tail++] = (short) east;
                }
            } else if (x == 0x00F) {
                mask |= 1 << 5; // EAST
                int west = idx - 1;
                if (!bitSet.get(west)) {
                    bitSet.set(west);
                    queue[tail++] = (short) west;
                }
            } else {
                int west = idx - 1;
                if (!bitSet.get(west)) {
                    bitSet.set(west);
                    queue[tail++] = (short) west;
                }
                int east = idx + 1;
                if (!bitSet.get(east)) {
                    bitSet.set(east);
                    queue[tail++] = (short) east;
                }
            }

            if (idx < 256) {
                mask |= 1; // DOWN
                int up = idx + 256;
                if (!bitSet.get(up)) {
                    bitSet.set(up);
                    queue[tail++] = (short) up;
                }
            } else if (idx >= 3840) {
                mask |= 1 << 1; // UP
                int down = idx - 256;
                if (!bitSet.get(down)) {
                    bitSet.set(down);
                    queue[tail++] = (short) down;
                }
            } else {
                int down = idx - 256;
                if (!bitSet.get(down)) {
                    bitSet.set(down);
                    queue[tail++] = (short) down;
                }
                int up = idx + 256;
                if (!bitSet.get(up)) {
                    bitSet.set(up);
                    queue[tail++] = (short) up;
                }
            }

            int z = idx & 0x0F0;
            if (z == 0) {
                mask |= 1 << 2; // NORTH
                int south = idx + 16;
                if (!bitSet.get(south)) {
                    bitSet.set(south);
                    queue[tail++] = (short) south;
                }
            } else if (z == 0x0F0) {
                mask |= 1 << 3; // SOUTH
                int north = idx - 16;
                if (!bitSet.get(north)) {
                    bitSet.set(north);
                    queue[tail++] = (short) north;
                }
            } else {
                int north = idx - 16;
                if (!bitSet.get(north)) {
                    bitSet.set(north);
                    queue[tail++] = (short) north;
                }
                int south = idx + 16;
                if (!bitSet.get(south)) {
                    bitSet.set(south);
                    queue[tail++] = (short) south;
                }
            }
        }
        return mask;
    }
}
