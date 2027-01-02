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

package lomka.starl.common.math.traversal;

import java.util.Collections;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Spliterator;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import net.minecraft.core.BlockPos;

/** Allocation-light iterables, spliterators, and traversals backing {@code BlockPosM}. */
public final class BlockPosTraversal {

    private BlockPosTraversal() {}

    public static Iterable<BlockPos> betweenClosed(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        if (minX > maxX || minY > maxY || minZ > maxZ) {
            return Collections.emptyList();
        }
        return new BetweenClosedIterable(minX, minY, minZ, maxX, maxY, maxZ);
    }

    public static Stream<BlockPos> betweenClosedStream(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        if (minX > maxX || minY > maxY || minZ > maxZ) {
            return Stream.empty();
        }
        return StreamSupport.stream(new BetweenClosedSpliterator(minX, minY, minZ, maxX, maxY, maxZ), false);
    }

    public static Iterable<BlockPos> withinManhattan(BlockPos origin, int rx, int ry, int rz) {
        if (rx < 0 || ry < 0 || rz < 0) {
            return Collections.emptyList();
        }
        int ox = origin.getX();
        int oy = origin.getY();
        int oz = origin.getZ();
        int maxDepth = rx + ry + rz;
        return () -> new ManhattanIterator(ox, oy, oz, rx, ry, rz, maxDepth);
    }

    public static Optional<BlockPos> findClosestMatch(BlockPos origin, int rx, int ry, Predicate<BlockPos> predicate) {
        if (rx < 0 || ry < 0) {
            return Optional.empty();
        }
        int maxDepth = rx + ry + rx;
        int ox = origin.getX();
        int oy = origin.getY();
        int oz = origin.getZ();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int depth = 0; depth <= maxDepth; depth++) {
            int maxX = Math.min(rx, depth);
            for (int x = -maxX; x <= maxX; x++) {
                int ax = Math.abs(x);
                int baseRem = depth - ax;
                int maxY = Math.min(ry, baseRem);
                for (int y = -maxY; y <= maxY; y++) {
                    int az = baseRem - Math.abs(y);
                    if (az <= rx) {
                        cursor.set(ox + x, oy + y, oz + az);
                        if (predicate.test(cursor)) {
                            return Optional.of(cursor);
                        }
                        if (az != 0) {
                            cursor.setZ(oz - az);
                            if (predicate.test(cursor)) {
                                return Optional.of(cursor);
                            }
                        }
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static final class BetweenClosedIterable implements Iterable<BlockPos> {
        private final int minX, minY, minZ, maxX, maxY, maxZ;

        BetweenClosedIterable(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
            this.minX = minX;
            this.minY = minY;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
        }

        @Override
        public Iterator<BlockPos> iterator() {
            return new BetweenClosedIterator(this.minX, this.minY, this.minZ, this.maxX, this.maxY, this.maxZ);
        }

        @Override
        public Spliterator<BlockPos> spliterator() {
            return new BetweenClosedSpliterator(this.minX, this.minY, this.minZ, this.maxX, this.maxY, this.maxZ);
        }

        @Override
        public void forEach(Consumer<? super BlockPos> action) {
            Objects.requireNonNull(action);
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            int x0 = this.minX, y0 = this.minY, z0 = this.minZ;
            int x1 = this.maxX, y1 = this.maxY, z1 = this.maxZ;
            if (x1 == Integer.MAX_VALUE || y1 == Integer.MAX_VALUE || z1 == Integer.MAX_VALUE) {
                for (int z = z0; ; z++) {
                    for (int y = y0; ; y++) {
                        for (int x = x0; ; x++) {
                            action.accept(cursor.set(x, y, z));
                            if (x == x1) break;
                        }
                        if (y == y1) break;
                    }
                    if (z == z1) break;
                }
                return;
            }
            for (int z = z0; z <= z1; z++) {
                for (int y = y0; y <= y1; y++) {
                    for (int x = x0; x <= x1; x++) {
                        action.accept(cursor.set(x, y, z));
                    }
                }
            }
        }
    }

    private static final class BetweenClosedIterator implements Iterator<BlockPos> {
        private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        private final int minX, minY, maxX, maxY, maxZ;
        private int x, y, z;
        private boolean hasNext = true;

        BetweenClosedIterator(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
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
            int cx = this.x;
            BlockPos ret = this.cursor.set(cx, this.y, this.z);
            if (cx < this.maxX) {
                this.x = cx + 1;
            } else {
                this.advanceYZ();
            }
            return ret;
        }

        private void advanceYZ() {
            this.x = this.minX;
            int cy = this.y;
            if (cy < this.maxY) {
                this.y = cy + 1;
            } else {
                this.y = this.minY;
                int cz = this.z;
                if (cz < this.maxZ) {
                    this.z = cz + 1;
                } else {
                    this.hasNext = false;
                }
            }
        }
    }

    private static final class BetweenClosedSpliterator implements Spliterator<BlockPos> {
        private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        private final int minX, minY, maxX, maxY, maxZ;
        private int x, y, z;
        private boolean hasNext = true;

        BetweenClosedSpliterator(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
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
        public boolean tryAdvance(Consumer<? super BlockPos> action) {
            Objects.requireNonNull(action);
            if (!this.hasNext) {
                return false;
            }
            BlockPos ret = this.cursor.set(this.x, this.y, this.z);
            this.step();
            action.accept(ret);
            return true;
        }

        @Override
        public void forEachRemaining(Consumer<? super BlockPos> action) {
            Objects.requireNonNull(action);
            while (this.hasNext) {
                BlockPos ret = this.cursor.set(this.x, this.y, this.z);
                this.step();
                action.accept(ret);
            }
        }

        private void step() {
            if (this.x < this.maxX) {
                this.x++;
            } else {
                this.x = this.minX;
                if (this.y < this.maxY) {
                    this.y++;
                } else {
                    this.y = this.minY;
                    if (this.z < this.maxZ) {
                        this.z++;
                    } else {
                        this.hasNext = false;
                    }
                }
            }
        }

        @Override
        public Spliterator<BlockPos> trySplit() {
            return null;
        }

        @Override
        public long estimateSize() {
            if (!this.hasNext) {
                return 0L;
            }
            long dx = (long) this.maxX - this.minX + 1L;
            long dy = (long) this.maxY - this.minY + 1L;
            return ((long) this.maxZ - this.z) * dx * dy + ((long) this.maxY - this.y) * dx + ((long) this.maxX - this.x + 1L);
        }

        @Override
        public int characteristics() {
            return Spliterator.ORDERED | Spliterator.SIZED | Spliterator.NONNULL;
        }
    }

    private static final class ManhattanIterator implements Iterator<BlockPos> {
        private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        private final int ox, oy, oz, rx, ry, rz, maxDepth;
        private int depth, maxX, maxY, x, y, remZ;
        private boolean hasNext = true;
        private boolean zMirror;

        ManhattanIterator(int ox, int oy, int oz, int rx, int ry, int rz, int maxDepth) {
            this.ox = ox;
            this.oy = oy;
            this.oz = oz;
            this.rx = rx;
            this.ry = ry;
            this.rz = rz;
            this.maxDepth = maxDepth;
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
            if (this.zMirror) {
                this.zMirror = false;
                this.cursor.setZ(this.oz - this.remZ);
                BlockPos ret = this.cursor;
                this.advance();
                return ret;
            }
            this.cursor.set(this.ox + this.x, this.oy + this.y, this.oz + this.remZ);
            if (this.remZ != 0) {
                this.zMirror = true;
                return this.cursor;
            }
            BlockPos ret = this.cursor;
            this.advance();
            return ret;
        }

        private void advance() {
            while (true) {
                this.y++;
                if (this.y > this.maxY) {
                    this.x++;
                    if (this.x > this.maxX) {
                        this.depth++;
                        if (this.depth > this.maxDepth) {
                            this.hasNext = false;
                            return;
                        }
                        this.maxX = Math.min(this.rx, this.depth);
                        this.x = -this.maxX;
                    }
                    this.maxY = Math.min(this.ry, this.depth - Math.abs(this.x));
                    this.y = -this.maxY;
                }
                int az = this.depth - Math.abs(this.x) - Math.abs(this.y);
                if (az <= this.rz) {
                    this.remZ = az;
                    return;
                }
            }
        }
    }
}
