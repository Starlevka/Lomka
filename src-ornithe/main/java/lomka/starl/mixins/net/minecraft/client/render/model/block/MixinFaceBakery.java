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

package lomka.starl.mixins.net.minecraft.client.render.model.block;

import net.minecraft.client.render.model.block.FaceBakery;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/**
 * The Ornithe half of {@code MixinFaceBakery}, in the Feather names this loader ships: the class is
 * {@code client.render.model.block.FaceBakery}, the side enum is {@code util.math.Direction} and the
 * selector is {@code getFacing(int[])} rather than
 * {@code getFacingFromVertexData(int[])}. The bodies underneath are the same on 1.8.9 and 1.12.2,
 * and the selection is identical to the Forge one.
 *
 * <p>Vanilla crosses two edge vectors, normalizes and then loops {@code Direction.values()},
 * allocating a vector per side to hold an axis constant. Each of those dots is one component of the
 * unit normal, so the loop collapses onto six comparisons.
 *
 * <p><b>The guard is the equivalence.</b> Vanilla's dot keeps two {@code 0 * other} terms and
 * {@code 0 * NaN} is NaN, so one non-finite component poisons all six and the loop falls through to
 * {@code UP}. Without the test below a candidate that read only the live component would answer
 * {@code EAST} at {@code Float.MIN_VALUE}, where the cross product squares to zero and the
 * normalized components become one infinite and two NaN. A real side is nameable only while the
 * magnitude is finite and positive.
 *
 * <p>The division itself stays: a positive scale preserves the comparisons, but rounding it out can
 * merge two components an ulp apart into a tie and lose the strict {@code > best} hit. Against the
 * real method over 2 726 214 inputs the unscaled form disagrees on 1 554 249 of them.
 *
 * <p>Gated {@code >=1.8}: {@code FaceBakery} arrived with block models in 1.8, and on 1.7.10
 * {@code @Overwrite} cannot resolve a target in this build anyway.
 */
@Mixin(FaceBakery.class)
public abstract class MixinFaceBakery {

	/**
	 * @author Starlev
	 * @reason Read the dominant component of the normalized cross product directly instead of
	 * 		   looping {@code Direction.values()} with one allocated vector per side. The pair
	 * 		   order, the strict first-match test and the {@code UP} fallback are vanilla's.
	 */
	@Overwrite
	public static Direction getFacing(int[] data) {
		float ax = Float.intBitsToFloat(data[0]),  ay = Float.intBitsToFloat(data[1]),  az = Float.intBitsToFloat(data[2]);
		float bx = Float.intBitsToFloat(data[7]),  by = Float.intBitsToFloat(data[8]),  bz = Float.intBitsToFloat(data[9]);
		float cx = Float.intBitsToFloat(data[14]), cy = Float.intBitsToFloat(data[15]), cz = Float.intBitsToFloat(data[16]);

		float ux = ax - bx, uy = ay - by, uz = az - bz;
		float wx = cx - bx, wy = cy - by, wz = cz - bz;

		float nx = wy * uz - wz * uy;
		float ny = wz * ux - wx * uz;
		float nz = wx * uy - wy * ux;

		float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
		if (!(length > 0.0F) || !Float.isFinite(length)) {
			return Direction.UP;
		}
		nx /= length;
		ny /= length;
		nz /= length;

		Direction result = null;
		float best = 0.0F;

		if (ny < 0.0F) {
			if (-ny > best) { best = -ny; result = Direction.DOWN; }
		} else if (ny > best) { best = ny; result = Direction.UP; }

		if (nz < 0.0F) {
			if (-nz > best) { best = -nz; result = Direction.NORTH; }
		} else if (nz > best) { best = nz; result = Direction.SOUTH; }

		if (nx < 0.0F) {
			if (-nx > best) { best = -nx; result = Direction.WEST; }
		} else if (nx > best) { best = nx; result = Direction.EAST; }

		return result == null ? Direction.UP : result;
	}
}
//$ end