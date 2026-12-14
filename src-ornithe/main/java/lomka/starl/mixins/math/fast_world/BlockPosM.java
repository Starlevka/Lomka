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

package lomka.starl.mixins.math.fast_world;

import java.util.Iterator;
import java.util.NoSuchElementException;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;

/**
 * Replaces vanilla's {@code AbstractIterator}-backed region iteration in {@link BlockPos} with
 * direct {@link Iterator} implementations, removing per-step state machine checks, endpoint
 * {@link BlockPos} allocations, and per-step bound lookups.
 */
@Mixin(BlockPos.class)
public abstract class BlockPosM {

    @Unique
    private static Iterable<BlockPos> lomka$boxIterable(
        final int minX, final int minY, final int minZ,
        final int maxX, final int maxY, final int maxZ
    ) {
        return new Iterable<BlockPos>() {
            @Override
            public Iterator<BlockPos> iterator() {
                return new Iterator<BlockPos>() {
                    private int x = minX;
                    private int y = minY;
                    private int z = minZ;
                    private boolean hasNext = true;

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
                        if (this.x < maxX) {
                            this.x++;
                        } else if (this.y < maxY) {
                            this.x = minX;
                            this.y++;
                        } else if (this.z < maxZ) {
                            this.x = minX;
                            this.y = minY;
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
                };
            }
        };
    }

    @Unique
    private static Iterable<BlockPos.Mutable> lomka$mutableBoxIterable(
        final int minX, final int minY, final int minZ,
        final int maxX, final int maxY, final int maxZ
    ) {
        return new Iterable<BlockPos.Mutable>() {
            @Override
            public Iterator<BlockPos.Mutable> iterator() {
                return new Iterator<BlockPos.Mutable>() {
                    private final BlockPos.Mutable pos = new BlockPos.Mutable(minX, minY, minZ);
                    private boolean first = true;

                    @Override
                    public boolean hasNext() {
                        return this.first
                            || this.pos.getX() != maxX
                            || this.pos.getY() != maxY
                            || this.pos.getZ() != maxZ;
                    }

                    @Override
                    public BlockPos.Mutable next() {
                        if (this.first) {
                            this.first = false;
                            return this.pos;
                        }
                        int x = this.pos.getX();
                        int y = this.pos.getY();
                        int z = this.pos.getZ();
                        if (x < maxX) {
                            x++;
                        } else if (y < maxY) {
                            x = minX;
                            y++;
                        } else if (z < maxZ) {
                            x = minX;
                            y = minY;
                            z++;
                        } else {
                            throw new NoSuchElementException();
                        }
                        this.pos.set(x, y, z);
                        return this.pos;
                    }

                    @Override
                    public void remove() {
                        throw new UnsupportedOperationException();
                    }
                };
            }
        };
    }

    /**
     * @author Starlev
     * @reason Replaces Guava {@code AbstractIterator} overhead and endpoint {@link BlockPos} allocations with a direct iterator over primitive bounds.
     */
    @Overwrite
    public static Iterable<BlockPos> iterateRegion(BlockPos from, BlockPos to) {
        return lomka$boxIterable(
            Math.min(from.getX(), to.getX()),
            Math.min(from.getY(), to.getY()),
            Math.min(from.getZ(), to.getZ()),
            Math.max(from.getX(), to.getX()),
            Math.max(from.getY(), to.getY()),
            Math.max(from.getZ(), to.getZ())
        );
    }

//$ if >=1.12
    /**
     * @author Starlev
     * @reason Replaces Guava {@code AbstractIterator} state-machine overhead with a direct iterator and safely normalizes bounds.
     */
    @Overwrite
    public static Iterable<BlockPos> iterateRegion(int x1, int y1, int z1, int x2, int y2, int z2) {
        return lomka$boxIterable(
            Math.min(x1, x2),
            Math.min(y1, y2),
            Math.min(z1, z2),
            Math.max(x1, x2),
            Math.max(y1, y2),
            Math.max(z1, z2)
        );
    }
//$ end

    /**
     * @author Starlev
     * @reason Replaces Guava {@code AbstractIterator} overhead and endpoint {@link BlockPos} allocations with a direct mutable-position iterator.
     */
    @Overwrite
    public static Iterable<BlockPos.Mutable> iterateRegionMutable(BlockPos from, BlockPos to) {
        return lomka$mutableBoxIterable(
            Math.min(from.getX(), to.getX()),
            Math.min(from.getY(), to.getY()),
            Math.min(from.getZ(), to.getZ()),
            Math.max(from.getX(), to.getX()),
            Math.max(from.getY(), to.getY()),
            Math.max(from.getZ(), to.getZ())
        );
    }

//$ if >=1.12
    /**
     * @author Starlev
     * @reason Replaces Guava {@code AbstractIterator} state-machine overhead with a direct mutable-position iterator and safely normalizes bounds.
     */
    @Overwrite
    public static Iterable<BlockPos.Mutable> iterateRegionMutable(int x1, int y1, int z1, int x2, int y2, int z2) {
        return lomka$mutableBoxIterable(
            Math.min(x1, x2),
            Math.min(y1, y2),
            Math.min(z1, z2),
            Math.max(x1, x2),
            Math.max(y1, y2),
            Math.max(z1, z2)
        );
    }
//$ end
}
//$ end
