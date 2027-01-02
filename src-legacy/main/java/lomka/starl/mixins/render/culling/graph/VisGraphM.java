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
import lomka.starl.common.render.culling.VisGraphFloodFill;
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
 * {@link VisGraph#computeVisibility()} with a reusable primitive {@code int[4096]} BFS queue and
 * bitmask tracking in {@link VisGraphFloodFill}.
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
     * @reason Reuses a per-thread primitive BFS queue, skips already-set face pairs, and exits early once all 21 pairs are visible.
     */
    @Overwrite
    public SetVisibility computeVisibility() {
        SetVisibility visibility = new SetVisibility();

        if (4096 - this.empty < 256) {
            visibility.setAllVisible(true);
        } else if (this.empty == 0) {
            visibility.setAllVisible(false);
        } else {
            int[] queue = VisGraphFloodFill.SCRATCH_QUEUE.get();
            long appliedPairs = 0L;
            for (int edgeIndex : INDEX_OF_EDGES) {
                if (!this.bitSet.get(edgeIndex)) {
                    int mask = VisGraphFloodFill.floodFillMask(this.bitSet, edgeIndex, queue);
                    if (mask == 0x3F) {
                        visibility.setAllVisible(true);
                        return visibility;
                    }
                    for (int m1 = mask; m1 != 0; m1 &= m1 - 1) {
                        int o1 = Integer.numberOfTrailingZeros(m1);
                        EnumFacing d1 = LOMKA_FACINGS[o1];
                        int row = o1 * 6;
                        for (int m2 = m1; m2 != 0; m2 &= m2 - 1) {
                            int o2 = Integer.numberOfTrailingZeros(m2);
                            long pairBit = 1L << (row + o2);
                            if ((appliedPairs & pairBit) == 0L) {
                                appliedPairs |= pairBit;
                                visibility.setVisible(d1, LOMKA_FACINGS[o2], true);
                            }
                        }
                    }
                    if (appliedPairs == VisGraphFloodFill.ALL_21_PAIRS) {
                        return visibility;
                    }
                }
            }
        }

        return visibility;
    }
}
//$ end
