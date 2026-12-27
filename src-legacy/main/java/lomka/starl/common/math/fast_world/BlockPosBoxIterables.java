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

package lomka.starl.common.math.fast_world;

import java.util.Iterator;
import java.util.NoSuchElementException;
//$ if >=1.12
import net.minecraft.util.math.BlockPos;
//$ else
import net.minecraft.util.BlockPos;
//$ end

/**
 * Direct {@link Iterable} and {@link Iterator} implementations for {@link BlockPos} box traversal.
 * Kept outside {@code @Mixin} classes because SpongeMixin's {@code InnerClassGenerator} rejects
 * nested inner classes inside mixin anonymous classes ({@code ...$1$1}).
 */
public final class BlockPosBoxIterables {

    private BlockPosBoxIterables() {}

    public static Iterable<BlockPos> boxIterable(
        final int minX, final int minY, final int minZ,
        final int maxX, final int maxY, final int maxZ
    ) {
        return new BoxIterable(minX, minY, minZ, maxX, maxY, maxZ);
    }

    public static Iterable<BlockPos.MutableBlockPos> mutableBoxIterable(
        final int minX, final int minY, final int minZ,
        final int maxX, final int maxY, final int maxZ
    ) {
        return new MutableBoxIterable(minX, minY, minZ, maxX, maxY, maxZ);
    }

    private static final class BoxIterable implements Iterable<BlockPos> {
        private final int minX, minY, minZ, maxX, maxY, maxZ;

        BoxIterable(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
            this.minX = minX;
            this.minY = minY;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
        }

        @Override
        public Iterator<BlockPos> iterator() {
            return new BoxIterator(this.minX, this.minY, this.minZ, this.maxX, this.maxY, this.maxZ);
        }
    }

    private static final class BoxIterator implements Iterator<BlockPos> {
        private final int minX, minY, maxX, maxY, maxZ;
        private int x, y, z;
        private boolean hasNext = true;

        BoxIterator(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
            this.minX = minX;
            this.minY = minY;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
            this.x = minX;
            this.y = minY;
            this.z = minZ;
        }

        @Override
        public boolean hasNext() {
            return this.hasNext;
        }

        @Override
        public BlockPos next() {
            if (!this.hasNext) {
                throw new NoSuchElementException();
            }
            BlockPos result = new BlockPos(this.x, this.y, this.z);
            if (this.x < this.maxX) {
                this.x++;
            } else if (this.y < this.maxY) {
                this.x = this.minX;
                this.y++;
            } else if (this.z < this.maxZ) {
                this.x = this.minX;
                this.y = this.minY;
                this.z++;
            } else {
                this.hasNext = false;
            }
            return result;
        }

        @Override
        public void remove() {
            throw new UnsupportedOperationException();
        }
    }

    private static final class MutableBoxIterable implements Iterable<BlockPos.MutableBlockPos> {
        private final int minX, minY, minZ, maxX, maxY, maxZ;

        MutableBoxIterable(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
            this.minX = minX;
            this.minY = minY;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
        }

        @Override
        public Iterator<BlockPos.MutableBlockPos> iterator() {
            return new MutableBoxIterator(this.minX, this.minY, this.minZ, this.maxX, this.maxY, this.maxZ);
        }
    }

    private static final class MutableBoxIterator implements Iterator<BlockPos.MutableBlockPos> {
        private final int minX, minY, maxX, maxY, maxZ;
        private final BlockPos.MutableBlockPos pos;
        private boolean first = true;

        MutableBoxIterator(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
            this.minX = minX;
            this.minY = minY;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
            this.pos = new BlockPos.MutableBlockPos(minX, minY, minZ);
        }

        @Override
        public boolean hasNext() {
            return this.first
                || this.pos.getX() != this.maxX
                || this.pos.getY() != this.maxY
                || this.pos.getZ() != this.maxZ;
        }

        @Override
        public BlockPos.MutableBlockPos next() {
            if (this.first) {
                this.first = false;
                return this.pos;
            }
            int x = this.pos.getX();
            int y = this.pos.getY();
            int z = this.pos.getZ();
            if (x < this.maxX) {
                x++;
            } else if (y < this.maxY) {
                x = this.minX;
                y++;
            } else if (z < this.maxZ) {
                x = this.minX;
                y = this.minY;
                z++;
            } else {
                throw new NoSuchElementException();
            }
//$ if >=1.12
            this.pos.setPos(x, y, z);
//$ else
            this.pos.set(x, y, z);
//$ end
            return this.pos;
        }

        @Override
        public void remove() {
            throw new UnsupportedOperationException();
        }
    }
}
//$ end
