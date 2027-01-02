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
import lomka.starl.common.render.culling.VisGraphFloodFill;
import net.minecraft.client.renderer.chunk.VisGraph;
import net.minecraft.client.renderer.chunk.VisibilitySet;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(VisGraph.class)
public abstract class VisGraphM {

    @Shadow @Final private static Direction[] DIRECTIONS;
    @Shadow @Final private static int[] INDEX_OF_EDGES;
    @Shadow @Final private BitSet bitSet;

    @Shadow private int empty;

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
            short[] queue = VisGraphFloodFill.SCRATCH_QUEUE.get();
            long appliedPairs = 0L;
            for (int i : INDEX_OF_EDGES) {
                if (!this.bitSet.get(i)) {
                    int mask = VisGraphFloodFill.floodFillMask(this.bitSet, i, queue);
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
                    if (appliedPairs == VisGraphFloodFill.ALL_21_PAIRS) {
                        return visibilitySet;
                    }
                }
            }
        }
        return visibilitySet;
    }
}
