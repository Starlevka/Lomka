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
 * {@link ChunkOcclusionGraph#resolve()} with a primitive {@code int[4096]} BFS queue and a 6-bit
 * direction bitmask.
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
     * @reason Avoids boxing, EnumSet, and ArrayDeque allocations during chunk occlusion flood-fill.
     */
    @Overwrite
    public OcclusionData resolve() {
        OcclusionData data = new OcclusionData();

        if (4096 - this.empty < 256) {
            data.fill(true);
        } else if (this.empty == 0) {
            data.fill(false);
        } else {
            for (int edgeIndex : EDGE_POINTS) {
                if (!this.closed.get(edgeIndex)) {
                    int mask = this.lomka$floodFillMask(edgeIndex);
                    if (mask != 0) {
                        for (int a = 0; a < 6; a++) {
                            if ((mask & (1 << a)) != 0) {
                                Direction da = LOMKA_DIRECTIONS[a];
                                for (int b = a; b < 6; b++) {
                                    if ((mask & (1 << b)) != 0) {
                                        data.set(da, LOMKA_DIRECTIONS[b], true);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        return data;
    }

    @Unique
    private int lomka$floodFillMask(int startIndex) {
        int[] queue = new int[4096];
        int head = 0;
        int tail = 0;

        this.closed.set(startIndex, true);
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
                if (!this.closed.get(n)) {
                    this.closed.set(n, true);
                    queue[tail++] = n;
                }
            }
            if (y < 15) {
                int n = pos + 256;
                if (!this.closed.get(n)) {
                    this.closed.set(n, true);
                    queue[tail++] = n;
                }
            }
            if (z > 0) {
                int n = pos - 16;
                if (!this.closed.get(n)) {
                    this.closed.set(n, true);
                    queue[tail++] = n;
                }
            }
            if (z < 15) {
                int n = pos + 16;
                if (!this.closed.get(n)) {
                    this.closed.set(n, true);
                    queue[tail++] = n;
                }
            }
            if (x > 0) {
                int n = pos - 1;
                if (!this.closed.get(n)) {
                    this.closed.set(n, true);
                    queue[tail++] = n;
                }
            }
            if (x < 15) {
                int n = pos + 1;
                if (!this.closed.get(n)) {
                    this.closed.set(n, true);
                    queue[tail++] = n;
                }
            }
        }

        return mask;
    }
}
//$ end
