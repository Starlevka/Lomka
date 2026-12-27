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

import lomka.starl.common.math.fast_world.BlockPosBoxIterables;
//$ if >=1.12
import net.minecraft.util.math.BlockPos;
//$ else
import net.minecraft.util.BlockPos;
//$ end
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/**
 * Replaces vanilla's {@code AbstractIterator}-backed box iteration in {@link BlockPos} with direct
 * {@link java.util.Iterator} implementations, removing per-step state machine checks, {@link BlockPos}
 * bound-endpoint allocations, and virtual coordinate field reads inside inner loops.
 */
@Mixin(BlockPos.class)
public abstract class BlockPosM {

    /**
     * @author Starlev
     * @reason Replaces Guava {@code AbstractIterator} overhead and endpoint {@link BlockPos} allocations with a direct iterator over primitive bounds.
     */
    @Overwrite
    public static Iterable<BlockPos> getAllInBox(BlockPos from, BlockPos to) {
        return BlockPosBoxIterables.boxIterable(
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
    public static Iterable<BlockPos> getAllInBox(int x1, int y1, int z1, int x2, int y2, int z2) {
        return BlockPosBoxIterables.boxIterable(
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
    public static Iterable<BlockPos.MutableBlockPos> getAllInBoxMutable(BlockPos from, BlockPos to) {
        return BlockPosBoxIterables.mutableBoxIterable(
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
    public static Iterable<BlockPos.MutableBlockPos> getAllInBoxMutable(int x1, int y1, int z1, int x2, int y2, int z2) {
        return BlockPosBoxIterables.mutableBoxIterable(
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
