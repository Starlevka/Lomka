//$ if >=1.12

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
import net.minecraft.client.renderer.chunk.SetVisibility;
import net.minecraft.client.renderer.chunk.VisGraph;
import net.minecraft.util.EnumFacing;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Replaces boxed {@code ArrayDeque<Integer>} and {@code EnumSet<EnumFacing>} allocations in
 * {@link VisGraph#computeVisibility()} with a primitive {@code int[4096]} BFS queue and a 6-bit
 * facing bitmask.
 */
@Mixin(VisGraph.class)
public class VisGraphM {

    @Unique
    private static final EnumFacing[] LOMKA_FACINGS = new EnumFacing[] {
        EnumFacing.DOWN,
        EnumFacing.UP,
        EnumFacing.NORTH,
        EnumFacing.SOUTH,
        EnumFacing.WEST,
        EnumFacing.EAST
    };

    @Shadow
    @Final
    private BitSet bitSet;

    @Shadow
    @Final
    private static int[] INDEX_OF_EDGES;

    @Shadow
    private int empty;

    /**
     * @author Starlev
     * @reason Avoids boxing, EnumSet, and ArrayDeque allocations during chunk visibility flood-fill.
     */
    @Overwrite
    public SetVisibility computeVisibility() {
        SetVisibility visibility = new SetVisibility();

        if (4096 - this.empty < 256) {
            visibility.setAllVisible(true);
        } else if (this.empty == 0) {
            visibility.setAllVisible(false);
        } else {
            for (int edgeIndex : INDEX_OF_EDGES) {
                if (!this.bitSet.get(edgeIndex)) {
                    int mask = this.lomka$floodFillMask(edgeIndex);
                    if (mask != 0) {
                        for (int a = 0; a < 6; a++) {
                            if ((mask & (1 << a)) != 0) {
                                EnumFacing da = LOMKA_FACINGS[a];
                                for (int b = a; b < 6; b++) {
                                    if ((mask & (1 << b)) != 0) {
                                        visibility.setVisible(da, LOMKA_FACINGS[b], true);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        return visibility;
    }

    @Unique
    private int lomka$floodFillMask(int startIndex) {
        int[] queue = new int[4096];
        int head = 0;
        int tail = 0;

        this.bitSet.set(startIndex, true);
        queue[tail++] = startIndex;

        int mask = 0;
        while (head < tail) {
            int pos = queue[head++];
            int x = pos & 15;
            int y = (pos >> 8) & 15;
            int z = (pos >> 4) & 15;

            if (x == 0) {
                mask |= 1 << 4;
            } else if (x == 15) {
                mask |= 1 << 5;
            }

            if (y == 0) {
                mask |= 1 << 0;
            } else if (y == 15) {
                mask |= 1 << 1;
            }

            if (z == 0) {
                mask |= 1 << 2;
            } else if (z == 15) {
                mask |= 1 << 3;
            }

            if (y > 0) {
                int n = pos - 256;
                if (!this.bitSet.get(n)) {
                    this.bitSet.set(n, true);
                    queue[tail++] = n;
                }
            }
            if (y < 15) {
                int n = pos + 256;
                if (!this.bitSet.get(n)) {
                    this.bitSet.set(n, true);
                    queue[tail++] = n;
                }
            }
            if (z > 0) {
                int n = pos - 16;
                if (!this.bitSet.get(n)) {
                    this.bitSet.set(n, true);
                    queue[tail++] = n;
                }
            }
            if (z < 15) {
                int n = pos + 16;
                if (!this.bitSet.get(n)) {
                    this.bitSet.set(n, true);
                    queue[tail++] = n;
                }
            }
            if (x > 0) {
                int n = pos - 1;
                if (!this.bitSet.get(n)) {
                    this.bitSet.set(n, true);
                    queue[tail++] = n;
                }
            }
            if (x < 15) {
                int n = pos + 1;
                if (!this.bitSet.get(n)) {
                    this.bitSet.set(n, true);
                    queue[tail++] = n;
                }
            }
        }

        return mask;
    }
}
//$ end
