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
//$ if <1.8
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//$ end
import net.minecraft.util.math.MathHelper;

/**
 * Replaces the bit-spread, De Bruijn lookup, pow2 round-up and angle wrapping on 1.8.9/1.12.2
 * via {@code @Overwrite}, and keeps only the hot {@code wrapDegrees} fast path via cancellable
 * {@code @Inject} on 1.7.10 (where {@code @Overwrite} fails to resolve {@code MathHelper} targets
 * under legacy Mixin AP, and {@code @Inject + CallbackInfoReturnable} makes cold helpers like
 * {@code smallestEncompassingPowerOfTwo} slower than vanilla on JDK 8).
 */
@Mixin(MathHelper.class)
public abstract class MathHelperM {

//$ if >=1.8
	/**
	 * @author Starlev
	 * @reason Replaces the five-step bit-spread with a single leading-zero intrinsic.
	 */
	@Overwrite
	public static int smallestEncompassingPowerOfTwo(int n) {
		if (n <= 0) {
			return n == Integer.MIN_VALUE ? n : 0;
		}
		return 1 << (32 - Integer.numberOfLeadingZeros(n - 1));
	}

	/**
	 * @author Starlev
	 * @reason Replaces the De Bruijn table lookup plus {@code isPowerOfTwo} with one leading-zero intrinsic.
	 */
	@Overwrite
	public static int log2(int n) {
		return n > 0 ? 31 - Integer.numberOfLeadingZeros(n) : n == Integer.MIN_VALUE ? 31 : -1;
	}

//$ if >=1.12
	/**
	 * @author Starlev
	 * @reason Replaces the bit-spread and De Bruijn table lookup with a single leading-zero intrinsic.
	 */
	@Overwrite
	public static int log2DeBruijn(int n) {
		return n > 0 ? 32 - Integer.numberOfLeadingZeros(n - 1) : n == Integer.MIN_VALUE ? 31 : 0;
	}
//$ end

	/**
	 * @author Starlev
	 * @reason Uses bitwise mask for positive power-of-two intervals while preserving non-pow2/negative semantics.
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
	@Inject(method = "wrapDegrees(F)F", at = @At("HEAD"), cancellable = true)
	private static void lomka$wrapDegreesFloat(float f, CallbackInfoReturnable<Float> cir) {
		if (f >= -180.0F) {
			if (f < 180.0F) {
				cir.setReturnValue(f);
			} else if (f < 540.0F) {
				cir.setReturnValue(f - 360.0F);
			}
		} else if (f >= -540.0F) {
			cir.setReturnValue(f + 360.0F);
		}
	}

	@Inject(method = "wrapDegrees(D)D", at = @At("HEAD"), cancellable = true)
	private static void lomka$wrapDegreesDouble(double d, CallbackInfoReturnable<Double> cir) {
		if (d >= -180.0D) {
			if (d < 180.0D) {
				cir.setReturnValue(d);
			} else if (d < 540.0D) {
				cir.setReturnValue(d - 360.0D);
			}
		} else if (d >= -540.0D) {
			cir.setReturnValue(d + 360.0D);
		}
	}
//$ end
}
