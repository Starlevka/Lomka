//$ if >=1.8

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
import net.minecraft.client.render.world.ChunkOcclusionGraph;
import net.minecraft.client.render.world.OcclusionData;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Replaces boxed {@code ArrayDeque<Integer>} and {@code EnumSet<Direction>} allocations in
 * {@link ChunkOcclusionGraph#resolve()} with a reusable primitive {@code int[4096]} BFS queue and
 * bitmask tracking in {@link VisGraphFloodFill}.
 */
@Mixin(ChunkOcclusionGraph.class)
public class ChunkOcclusionGraphM {

    @Unique
    private static final Direction[] LOMKA_DIRECTIONS = new Direction[] {
        Direction.DOWN,
        Direction.UP,
        Direction.NORTH,
        Direction.SOUTH,
        Direction.WEST,
        Direction.EAST
    };

    @Shadow @Final private BitSet closed;
    @Shadow @Final private static int[] EDGE_POINTS;

    @Shadow private int empty;

    /**
     * @author Starlev
     * @reason Reuses a per-thread primitive BFS queue, skips already-set face pairs, and exits early once all 21 pairs are visible.
     */
    @Overwrite
    public OcclusionData resolve() {
        OcclusionData data = new OcclusionData();

        if (4096 - this.empty < 256) {
            data.fill(true);
        } else if (this.empty == 0) {
            data.fill(false);
        } else {
            int[] queue = VisGraphFloodFill.SCRATCH_QUEUE.get();
            long appliedPairs = 0L;
            for (int edgeIndex : EDGE_POINTS) {
                if (!this.closed.get(edgeIndex)) {
                    int mask = VisGraphFloodFill.floodFillMask(this.closed, edgeIndex, queue);
                    if (mask == 0x3F) {
                        data.fill(true);
                        return data;
                    }
                    for (int m1 = mask; m1 != 0; m1 &= m1 - 1) {
                        int o1 = Integer.numberOfTrailingZeros(m1);
                        Direction d1 = LOMKA_DIRECTIONS[o1];
                        int row = o1 * 6;
                        for (int m2 = m1; m2 != 0; m2 &= m2 - 1) {
                            int o2 = Integer.numberOfTrailingZeros(m2);
                            long pairBit = 1L << (row + o2);
                            if ((appliedPairs & pairBit) == 0L) {
                                appliedPairs |= pairBit;
                                data.set(d1, LOMKA_DIRECTIONS[o2], true);
                            }
                        }
                    }
                    if (appliedPairs == VisGraphFloodFill.ALL_21_PAIRS) {
                        return data;
                    }
                }
            }
        }

        return data;
    }
}
//$ end
