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

import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Mth.class)
public class MthM {

    /**
     * @author Starlev
     * @reason Branchless leading-zero calculation replacing the De Bruijn lookup; matches vanilla across all int values.
     */
    @Overwrite
    public static int ceillog2(int i) {
        return -Integer.numberOfLeadingZeros(i - 1) & 31;
    }

    /**
     * @author Starlev
     * @reason Single-branch leading-zero count; (i - 1) < 0 excludes 0 and negatives except Integer.MIN_VALUE.
     */
    @Overwrite
    public static int log2(int i) {
        return (i - 1) < 0 ? -1 : 31 - Integer.numberOfLeadingZeros(i);
    }

    /**
     * @author Starlev
     * @reason Single-branch leading-zero shift; (i - 1) < 0 excludes 0 and negatives except Integer.MIN_VALUE.
     */
    @Overwrite
    public static int smallestEncompassingPowerOfTwo(int i) {
        int j = i - 1;
        return j < 0 ? 0 : 1 << -Integer.numberOfLeadingZeros(j);
    }

    //? if >=1.20 {
    /**
     * @author Starlev
     * @reason Uses an arithmetic shift for positive power-of-two divisors while keeping Math.floorDiv fallback.
     */
    @Overwrite
    public static int floorDiv(int i, int j) {
        if (j > 0 && (j & (j - 1)) == 0) {
            return i >> Integer.numberOfTrailingZeros(j);
        }
        return Math.floorDiv(i, j);
    }
    //?}

    //? if >=1.18 {
    /**
     * @author Starlev
     * @reason Uses a negated arithmetic shift for positive power-of-two divisors while preserving INT_MIN/INT_MAX overflow behavior.
     */
    @Overwrite
    public static int positiveCeilDiv(int i, int j) {
        if (j > 0 && (j & (j - 1)) == 0) {
            return -((-i) >> Integer.numberOfTrailingZeros(j));
        }
        return -Math.floorDiv(-i, j);
    }
    //?}

    /**
     * @author Starlev
     * @reason Uses a bitmask for positive power-of-two moduli while keeping Math.floorMod fallback.
     */
    @Overwrite
    public static int positiveModulo(int i, int j) {
        if (j > 0 && (j & (j - 1)) == 0) {
            return i & (j - 1);
        }
        return Math.floorMod(i, j);
    }

    /**
     * @author Starlev
     * @reason Fast path avoids double remainder calls in [-mod, mod) and preserves accuracy near zero.
     */
    @Overwrite
    public static float positiveModulo(float f, float f1) {
        if (f1 > 0.0F && f1 < Float.POSITIVE_INFINITY) {
            if (f >= 0.0F) {
                if (f < f1) {
                    return f + 0.0F;
                }
            } else if (f >= -f1) {
                float r = f + f1;
                return r >= f1 ? 0.0F : r;
            }
            if (Float.isFinite(f)) {
                float r = f % f1;
                if (r < 0.0F) {
                    r += f1;
                    return r >= f1 ? 0.0F : r;
                }
                return r + 0.0F;
            }
        }
        return (f % f1 + f1) % f1;
    }

    /**
     * @author Starlev
     * @reason Fast path avoids remainder in [-540, 540); float overload is omitted to avoid conflicting with Polydium.
     */
    @Overwrite
    public static double wrapDegrees(double d0) {
        if (d0 >= -180.0D) {
            if (d0 < 180.0D) {
                return d0;
            }
            if (d0 < 540.0D) {
                return d0 - 360.0D;
            }
        } else if (d0 >= -540.0D) {
            return d0 + 360.0D;
        }
        return lomka$wrapDegreesSlow(d0);
    }

    @Unique
    private static double lomka$wrapDegreesSlow(double d0) {
        double d1 = d0 % 360.0D;
        if (d1 >= 180.0D) {
            d1 -= 360.0D;
        }
        if (d1 < -180.0D) {
            d1 += 360.0D;
        }
        return d1;
    }

    /**
     * @author Starlev
     * @reason Uses Math.floor directly to avoid the double -> long -> double roundtrip in lfloor.
     */
    @Overwrite
    public static double frac(double d0) {
        return d0 - Math.floor(d0);
    }

    /**
     * @author Starlev
     * @reason Degree-11 Estrin minimax polynomial without LUTs or fastInvSqrt; ~4.7x more accurate than vanilla and avoids 1e200/1e-200 failure.
     */
    @Overwrite
    public static double atan2(double y, double x) {
        double ax = Math.abs(x);
        double ay = Math.abs(y);
        boolean swap = ay > ax;
        double mn = swap ? ax : ay;
        double mx = swap ? ay : ax;
        if (mx == 0.0D) {
            return Double.isNaN(mn) ? Double.NaN : 0.0D;
        }
        double z = mn / mx;
        double z2 = z * z;
        double z4 = z2 * z2;
        double r = z * ((0.9999772212714649D - 0.33262287992634254D * z2)
                + z4 * ((0.19354070766456755D - 0.1164273201127878D * z2)
                + z4 * (0.05264826003681504D - 0.011719488675493814D * z2)));
        if (swap) {
            r = 1.5707963267948966D - r;
        }
        if (x < 0.0D) {
            r = Math.PI - r;
        }
        return y < 0.0D ? -r : r;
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

}