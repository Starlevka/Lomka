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

import java.util.Spliterators.AbstractSpliterator;
import java.util.function.Consumer;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import net.minecraft.core.Cursor3D;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(SectionPos.class)
public abstract class SectionPosM {

    @Shadow
    public static int y(long packed) {
        throw new AssertionError();
    }

    @Shadow
    public static int z(long packed) {
        throw new AssertionError();
    }

    /**
     * @author Starlev
     * @reason Fast single-axis offsets; EAST/WEST become direct 64-bit adds because the X field occupies the top bits of the packed value.
     */
    @Overwrite
    public static long offset(long packed, Direction direction) {
        switch (direction) {
            case EAST:
                return packed + (1L << 42);
            case WEST:
                return packed - (1L << 42);
            case UP:
                return (packed & ~1048575L)
                     | (long) (y(packed) + 1 & 1048575);
            case DOWN:
                return (packed & ~1048575L)
                     | (long) (y(packed) - 1 & 1048575);
            case SOUTH:
                return (packed & ~4398045462528L)
                     | (((long) (z(packed) + 1) & 4194303L) << 20);
            case NORTH:
                return (packed & ~4398045462528L)
                     | (((long) (z(packed) - 1) & 4194303L) << 20);
            default:
                return packed;
        }
    }

    /**
     * @author Starlev
     * @reason Spliterator whose forEachRemaining steps the cursor directly instead of going through the per-element tryAdvance virtual call.
     */
    @Overwrite
    public static Stream<SectionPos> betweenClosedStream(final int minX, final int minY, final int minZ, final int maxX, final int maxY, final int maxZ) {
        return StreamSupport.stream(new AbstractSpliterator<SectionPos>((long) (maxX - minX + 1) * (long) (maxY - minY + 1) * (long) (maxZ - minZ + 1), 64) {
            final Cursor3D cursor = new Cursor3D(minX, minY, minZ, maxX, maxY, maxZ);

            @Override
            public boolean tryAdvance(Consumer<? super SectionPos> consumer) {
                if (this.cursor.advance()) {
                    consumer.accept(new SectionPos(this.cursor.nextX(), this.cursor.nextY(), this.cursor.nextZ()));
                    return true;
                }
                return false;
            }

            @Override
            public void forEachRemaining(Consumer<? super SectionPos> consumer) {
                while (this.cursor.advance()) {
                    consumer.accept(new SectionPos(this.cursor.nextX(), this.cursor.nextY(), this.cursor.nextZ()));
                }
            }
        }, false);
    }
}
