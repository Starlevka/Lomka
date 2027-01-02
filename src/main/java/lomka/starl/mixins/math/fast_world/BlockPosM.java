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

//? if <26.3 {
import java.util.Optional;
import java.util.function.Predicate;
//?}
import java.util.stream.Stream;
import lomka.starl.common.math.traversal.BlockPosTraversal;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(BlockPos.class)
public class BlockPosM {

    /**
     * @author Starlev
     * @reason Replaces axis divisions and Guava {@code AbstractIterator} overhead with direct stepped counters, a dedicated {@code forEach} fast path, and a {@code SIZED} spliterator.
     */
    @Overwrite
    public static Iterable<BlockPos> betweenClosed(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        return BlockPosTraversal.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ);
    }

    /**
     * @author Starlev
     * @reason Streams directly over a {@code SIZED} spliterator without wrapping an {@code Iterator} in {@code IteratorSpliterator}.
     */
    @Overwrite
    public static Stream<BlockPos> betweenClosedStream(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        return BlockPosTraversal.betweenClosedStream(minX, minY, minZ, maxX, maxY, maxZ);
    }

    //? if <26.3 {
    /**
     * @author Starlev
     * @reason Replaces Guava {@code AbstractIterator} state-machine overhead with a plain stepped diamond {@link java.util.Iterator}.
     */
    @Overwrite
    public static Iterable<BlockPos> withinManhattan(BlockPos origin, int rx, int ry, int rz) {
        return BlockPosTraversal.withinManhattan(origin, rx, ry, rz);
    }

    /**
     * @author Starlev
     * @reason Searches Manhattan shells directly with a reused {@code MutableBlockPos} instead of allocating an {@code Iterable} and {@code Iterator}.
     */
    @Overwrite
    public static Optional<BlockPos> findClosestMatch(BlockPos origin, int rx, int ry, Predicate<BlockPos> predicate) {
        return BlockPosTraversal.findClosestMatch(origin, rx, ry, predicate);
    }
    //?}
}