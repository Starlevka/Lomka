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

package lomka.starl.common.shapes;

import java.util.Arrays;
import java.util.BitSet;
import net.minecraft.world.phys.shapes.DiscreteVoxelShape;

/** A bounded decomposition paired with a privately owned snapshot of its source bits. */
public final class VoxelBoxCache {

    public static final int MAX_BITS = 4096;
    private static final int MAX_BOXES = 32;

    private final BitSet snapshot;
    private final int[] boxes;

    private VoxelBoxCache(BitSet snapshot, int[] boxes) {
        this.snapshot = snapshot;
        this.boxes = boxes;
    }

    public boolean matches(BitSet storage) {
        return this.snapshot.equals(storage);
    }

    /** Null means that the current decomposition exceeds the retention limit. */
    public int[] boxes() {
        return this.boxes;
    }

    public static VoxelBoxCache create(DiscreteVoxelShape shape, BitSet storage) {
        if (storage.getClass() != BitSet.class || storage.size() > MAX_BITS) {
            return null;
        }
        BitSet snapshot = (BitSet) storage.clone();
        Collector collector = new Collector();
        shape.forAllBoxes(collector, true);
        if (!snapshot.equals(storage)) {
            return null;
        }
        return new VoxelBoxCache(snapshot, collector.overflow ? null : Arrays.copyOf(collector.indices, collector.size));
    }

    private static final class Collector implements DiscreteVoxelShape.IntLineConsumer {
        private final int[] indices = new int[MAX_BOXES * 6];
        private int size;
        private boolean overflow;

        @Override
        public void consume(int x0, int y0, int z0, int x1, int y1, int z1) {
            if (this.size == this.indices.length) {
                this.overflow = true;
                return;
            }
            this.indices[this.size++] = x0;
            this.indices[this.size++] = y0;
            this.indices[this.size++] = z0;
            this.indices[this.size++] = x1;
            this.indices[this.size++] = y1;
            this.indices[this.size++] = z1;
        }
    }
}
