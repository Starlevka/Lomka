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

package lomka.starl.common.thirdparty.datastructium;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import net.minecraft.core.BlockPos;

/** Fixed-size section iteration adapted from DataStructium by ZZZank (MIT), originally based on ModernFix's iterator. */
public final class SectionPosIterator implements Iterator<BlockPos> {

    private final BlockPos.MutableBlockPos position = new BlockPos.MutableBlockPos();
    private final int baseX;
    private final int baseY;
    private final int baseZ;
    private int index;

    private SectionPosIterator(int baseX, int baseY, int baseZ) {
        this.baseX = baseX;
        this.baseY = baseY;
        this.baseZ = baseZ;
    }

    public static Stream<BlockPos> stream(int baseX, int baseY, int baseZ) {
        Iterable<BlockPos> positions = () -> new SectionPosIterator(baseX, baseY, baseZ);
        return StreamSupport.stream(positions.spliterator(), false);
    }

    @Override
    public boolean hasNext() {
        return this.index < 4096;
    }

    @Override
    public BlockPos next() {
        int current = this.index;
        if (current >= 4096) {
            throw new NoSuchElementException();
        }
        this.index = current + 1;
        return this.position.set(
            this.baseX + (current & 15),
            this.baseY + ((current >> 4) & 15),
            this.baseZ + ((current >> 8) & 15)
        );
    }
}
