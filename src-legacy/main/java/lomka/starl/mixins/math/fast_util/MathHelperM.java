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

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
//$ if >=1.12
import net.minecraft.util.math.MathHelper;
//$ else
import net.minecraft.util.MathHelper;
//$ end

/**
 * Port of {@code MixinMth} to 1.12.2, where the class is {@code MathHelper}. Only the members
 * that exist on this version come across: {@code ceillog2}, {@code binarySearch},
 * {@code unpackDegrees} and the {@code hsvToArgb} split are all 1.19+ or later.
 */
@Mixin(MathHelper.class)
public abstract class MathHelperM {

/**
	 * @author Starlev
	 * @reason Replaces the five-step bit-spread with a single leading-zero intrinsic. The
	 * 		   non-positive range is spelled out because vanilla returns 0 for every {@code n <= 0}
	 * 		   except {@code MIN_VALUE}, where the OR-cone saturates to {@code 0x7FFFFFFF} and the
	 * 		   {@code +1} overflows back to {@code MIN_VALUE}. {@code n == 1} needs no case of its
	 * 		   own: the shift amount is {@code 32 - nlz(0) = 0}, so the general form answers 1.
	 */
	@Overwrite
	//$ if >=1.12
	public static int smallestEncompassingPowerOfTwo(int n) {
	//$ else
	public static int roundUpToPowerOfTwo(int n) {
	//$ end
		if (n <= 0) {
			return n == Integer.MIN_VALUE ? n : 0;
		}
		return 1 << (32 - Integer.numberOfLeadingZeros(n - 1));
	}

	/**
	 * @author Starlev
	 * @reason Replaces the De Bruijn table lookup plus the {@code isPowerOfTwo} branch with one
	 * 		   leading-zero intrinsic. Vanilla answers {@code -1} for every {@code n <= 0} - the table
	 * 		   entry for zero minus the non-power-of-two correction - and that is reproduced exactly,
	 * 		   which a bare {@code 31 - numberOfLeadingZeros(n)} would not do. {@code MIN_VALUE} is the
	 * 		   one exception, because vanilla's {@code isPowerOfTwo} accepts it (the sign bit makes
	 * 		   {@code n & (n - 1)} zero) and therefore skips the correction, answering 31.
	 */
	@Overwrite
	//$ if >=1.12
	public static int log2(int n) {
	//$ else
	public static int calculateLogBaseTwo(int n) {
	//$ end
		return n > 0 ? 31 - Integer.numberOfLeadingZeros(n) : n == Integer.MIN_VALUE ? 31 : -1;
	}

	//$ if >=1.12
	/**
	 * @author Starlev
	 * @reason Replaces the bit-spread and De Bruijn table lookup with a single
	 * 		   leading-zero intrinsic, preserving vanilla results for non-positive values.
	 */
	@Overwrite
	public static int log2DeBruijn(int n) {
		return n > 0 ? 32 - Integer.numberOfLeadingZeros(n - 1) : n == Integer.MIN_VALUE ? 31 : 0;
	}
	//$ end

	//$ if >=1.8
	/**
	 * @author Starlev
	 * @reason Uses bitwise mask for positive power-of-two intervals, preserving vanilla zero
	 * 		   result, interval result when number is 0, negative interval behavior,
	 * 		   and division fallback for non-power-of-two intervals.
	 */
	@Overwrite
	public static int roundUp(int number, int interval) {
		if (interval > 0 && (interval & (interval - 1)) == 0) {
			if (number == 0) {
				return interval;
			}
			return number > 0 ? (number + interval - 1) & -interval : number & -interval;
		}
		if (interval == 0) {
			return 0;
		}
		if (number == 0) {
			return interval;
		}
		int divisor = number < 0 ? -interval : interval;
		int rem = number % divisor;
		return rem == 0 ? number : number + divisor - rem;
	}
	//$ end

	//$ if >=1.12
	/**
	 * @author Starlev
	 * @reason Fast path avoids float remainder in [-540, 540), matching modern MthM.
	 */
	@Overwrite
	public static float wrapDegrees(float f) {
		if (f >= -180.0F) {
			if (f < 180.0F) {
				return f;
			}
			if (f < 540.0F) {
				return f - 360.0F;
			}
		} else if (f >= -540.0F) {
			return f + 360.0F;
		}
		if ((f %= 360.0F) >= 180.0F) {
			f -= 360.0F;
		}
		if (f < -180.0F) {
			f += 360.0F;
		}
		return f;
	}

	/**
	 * @author Starlev
	 * @reason Fast path avoids double remainder in [-540, 540), matching modern MthM.
	 */
	@Overwrite
	public static double wrapDegrees(double d) {
		if (d >= -180.0D) {
			if (d < 180.0D) {
				return d;
			}
			if (d < 540.0D) {
				return d - 360.0D;
			}
		} else if (d >= -540.0D) {
			return d + 360.0D;
		}
		if ((d %= 360.0D) >= 180.0D) {
			d -= 360.0D;
		}
		if (d < -180.0D) {
			d += 360.0D;
		}
		return d;
	}
	//$ else
	/**
	 * @author Starlev
	 * @reason Fast path avoids float remainder in [-540, 540), matching modern MthM.
	 */
	@Overwrite
	public static float wrapAngleTo180_float(float f) {
		if (f >= -180.0F) {
			if (f < 180.0F) {
				return f;
			}
			if (f < 540.0F) {
				return f - 360.0F;
			}
		} else if (f >= -540.0F) {
			return f + 360.0F;
		}
		if ((f %= 360.0F) >= 180.0F) {
			f -= 360.0F;
		}
		if (f < -180.0F) {
			f += 360.0F;
		}
		return f;
	}

	/**
	 * @author Starlev
	 * @reason Fast path avoids double remainder in [-540, 540), matching modern MthM.
	 */
	@Overwrite
	public static double wrapAngleTo180_double(double d) {
		if (d >= -180.0D) {
			if (d < 180.0D) {
				return d;
			}
			if (d < 540.0D) {
				return d - 360.0D;
			}
		} else if (d >= -540.0D) {
			return d + 360.0D;
		}
		if ((d %= 360.0D) >= 180.0D) {
			d -= 360.0D;
		}
		if (d < -180.0D) {
			d += 360.0D;
		}
		return d;
	}
	//$ end
}
