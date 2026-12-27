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

//? if >=1.21.2 {
package lomka.starl.mixins.math.fast_util;

import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(ARGB.class)
public class ARGBM {

    /**
     * @author Starlev
     * @reason Folds the four per-channel integer divisions by 255 into exact reciprocal multiplies.
     */
    @Overwrite
    public static int multiply(int i, int j) {
        if (i == -1) return j;
        if (j == -1) return i;
        int a = ((i >>> 24) * (j >>> 24) * 32897) >>> 23;
        int r = (((i >> 16) & 255) * ((j >> 16) & 255) * 32897) >>> 23;
        int g = (((i >> 8) & 255) * ((j >> 8) & 255) * 32897) >>> 23;
        int b = ((i & 255) * (j & 255) * 32897) >>> 23;
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
//?}

//? if <1.21.2 {
/*package lomka.starl.mixins.math.fast_util;

import net.minecraft.util.FastColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(FastColor.ARGB32.class)
public class ARGBM {
*///?}

    /**
     * @author Starlev
     * @reason Short-circuits identity/zero blend factors and folds the four 8-bit multiplications into a single ~div-255 trick.
     */
    //? if <1.21.2 {
     /*@Overwrite
     public static int multiply(int i, int j) {
        if (i == -1) return j;
        if (j == -1) return i;
        if (i == 0 || j == 0) return 0;
        int a = (((i >>> 24) * (j >>> 24)) * 32897) >>> 23;
        int r = ((((i >>> 16) & 0xFF) * ((j >>> 16) & 0xFF)) * 32897) >>> 23;
        int g = ((((i >>> 8) & 0xFF) * ((j >>> 8) & 0xFF)) * 32897) >>> 23;
        int b = (((i & 0xFF) * (j & 0xFF)) * 32897) >>> 23;
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
     *///?}
}