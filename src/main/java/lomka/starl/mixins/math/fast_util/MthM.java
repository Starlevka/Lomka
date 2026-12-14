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

package lomka.starl.mixins.math.fast_util;

import java.util.function.IntPredicate;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(Mth.class)
public class MthM {

    /**
     * @author Starlev
     * @reason Uses Integer.numberOfLeadingZeros instead of the De Bruijn lookup.
     */
    @Overwrite
    public static int ceillog2(int i) {
        return i > 1 ? 32 - Integer.numberOfLeadingZeros(i - 1) : i == Integer.MIN_VALUE ? 31 : 0;
    }

    /**
     * @author Starlev
     * @reason Count leading zeros directly, preserving vanilla's result of 31 for MIN_VALUE and -1 for other non-positive inputs.
     */
    @Overwrite
    public static int log2(int i) {
        return i > 0 ? 31 - Integer.numberOfLeadingZeros(i) : i == Integer.MIN_VALUE ? 31 : -1;
    }

    /**
     * @author Starlev
     * @reason Replace bit spreading with leading-zero counting, preserving vanilla's non-positive inputs and integer overflow.
     */
    @Overwrite
    public static int smallestEncompassingPowerOfTwo(int i) {
        if (i <= 0) {
            return i == Integer.MIN_VALUE ? i : 0;
        }
        return 1 << (32 - Integer.numberOfLeadingZeros(i - 1));
    }

    /**
     * @author Starlev
     * @reason Use bitwise unsigned right shift instead of integer division.
     */
    @Overwrite
    public static int binarySearch(int i, int j, IntPredicate intpredicate) {
        if (j <= i) {
            return i;
        }
        int k = j - i;
        while (k > 0) {
            int l = k >>> 1;
            int i1 = i + l;
            if (intpredicate.test(i1)) {
                k = l;
            } else {
                i = i1 + 1;
                k -= l + 1;
            }
        }
        return i;
    }

    //? if >=1.18 {
    /**
     * @author Starlev
     * @reason Uses a bitmask for positive power-of-two multiples while keeping vanilla fallback.
     */
    @Overwrite
    public static int roundToward(int input, int multiple) {
        if (multiple > 0 && (multiple & (multiple - 1)) == 0) {
            return (input + multiple - 1) & -multiple;
        }
        return -Math.floorDiv(-input, multiple) * multiple;
    }
    //?}

    /**
     * @author Starlev
     * @reason Uses a bitmask for positive power-of-two multiples while keeping vanilla fallback.
     */
    //? if >=26.2 {
    /*@Overwrite
    public static long roundToward(long input, long multiple) {
        if (multiple > 0L && (multiple & (multiple - 1L)) == 0L) {
            return (input + multiple - 1L) & -multiple;
        }
        return -Math.floorDiv(-input, multiple) * multiple;
    }
    *///?}

    //? if >=1.21.4 {
    /**
     * @author Starlev
     * @reason Replace complex division and casts with a single float multiplication.
     */
    @Overwrite
    public static float unpackDegrees(byte b0) {
        return (float) b0 * 1.40625F;
    }
    //?}

}