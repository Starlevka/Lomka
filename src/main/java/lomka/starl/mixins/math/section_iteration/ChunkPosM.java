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

package lomka.starl.mixins.math.section_iteration;

import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import lomka.starl.common.math.traversal.ChunkPosSpliterator;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(ChunkPos.class)
public abstract class ChunkPosM {

    /**
     * @author Starlev
     * @reason Traverses rectangular chunk coordinate ranges with an unboxed spliterator, avoiding boundary ChunkPos allocations.
     */
    @Overwrite
    public static Stream<ChunkPos> rangeClosed(ChunkPos center, int radius) {
        //? if >=26.1 {
        /*int cx = center.x();*/
        /*int cz = center.z();*/
        //?} else {
        int cx = center.x;
        int cz = center.z;
        //?}
        return StreamSupport.stream(
                new ChunkPosSpliterator(cx - radius, cz - radius, cx + radius, cz + radius),
                false);
    }

    /**
     * @author Starlev
     * @reason Traverses rectangular chunk coordinate ranges with an unboxed spliterator implementing indexed bulk stepping in forEachRemaining.
     */
    @Overwrite
    public static Stream<ChunkPos> rangeClosed(ChunkPos from, ChunkPos to) {
        //? if >=26.1 {
        /*int fx = from.x();*/
        /*int fz = from.z();*/
        /*int tx = to.x();*/
        /*int tz = to.z();*/
        //?} else {
        int fx = from.x;
        int fz = from.z;
        int tx = to.x;
        int tz = to.z;
        //?}
        return StreamSupport.stream(
                new ChunkPosSpliterator(fx, fz, tx, tz),
                false);
    }
}
