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

package lomka.starl.mixins.render.model.baking;

import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.util.EnumFacing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/**
 * Port of the modern {@code FaceBakeryM} to 1.8.9 and 1.12.2, where the class already is
 * {@code FaceBakery} but the facing selector is still {@code getFacingFromVertexData(int[])} - the
 * ancestor of modern {@code findClosestDirection(Vector3f)}, and a byte-identical body on both
 * versions.
 *
 * <p>Vanilla reads three corners out of the quad, differences them into two edge vectors, crosses
 * those, normalizes the result and then loops {@code EnumFacing.values()} building one more vector
 * per side just to hold an axis constant. Every direction vector is an axis unit vector, so each dot
 * product collapses onto a single component of the normal - which is what the six comparisons below
 * are.
 *
 * <p><b>The guard is the equivalence, not a shortcut.</b> Vanilla's dot keeps its two
 * {@code 0 * other} terms and {@code 0 * NaN} is NaN, so a single non-finite component poisons all
 * six dot products and the loop stores nothing, leaving the {@code UP} fallback. Testing only the
 * live component instead would answer {@code EAST} where vanilla answers {@code UP}: at
 * {@code Float.MIN_VALUE} the cross product squares to zero, the magnitude is zero, one component
 * becomes infinite and the zero components become NaN. Vanilla can only name a real side while the
 * magnitude is finite and positive, which is exactly what is tested.
 *
 * <p>Kept deliberately: the division by the magnitude. A positive scale preserves both
 * {@code >= 0} and the strict {@code > best} ordering, so it looks removable - but rounding it out
 * can collapse two components that differ by an ulp onto the same value and turn a hit into a tie.
 * Measured against the real method over 2 726 214 inputs, dropping it disagrees on 1 554 249 of
 * them.
 *
 * <p>Gated {@code >=1.8}: {@code FaceBakery} arrived with block models in 1.8.
 */
@Mixin(FaceBakery.class)
public abstract class FaceBakeryM {

	/**
	 * @author Starlev
	 * @reason Read the dominant component of the normalized cross product directly instead of
	 * 		   looping {@code EnumFacing.values()} with one allocated vector per side. The pair
	 * 		   order, the strict first-match test and the {@code UP} fallback are vanilla's.
	 */
	@Overwrite
	public static EnumFacing getFacingFromVertexData(int[] data) {
		// Derive vertex stride from quad length to match OptiFine's extended shader vertex formats.
		int step = data.length / 4;
		int step2 = step * 2;
		float ax = Float.intBitsToFloat(data[0]),     ay = Float.intBitsToFloat(data[1]),     az = Float.intBitsToFloat(data[2]);
		float bx = Float.intBitsToFloat(data[step]),  by = Float.intBitsToFloat(data[step + 1]),  bz = Float.intBitsToFloat(data[step + 2]);
		float cx = Float.intBitsToFloat(data[step2]), cy = Float.intBitsToFloat(data[step2 + 1]), cz = Float.intBitsToFloat(data[step2 + 2]);

		float ux = ax - bx, uy = ay - by, uz = az - bz;
		float wx = cx - bx, wy = cy - by, wz = cz - bz;

		float nx = wy * uz - wz * uy;
		float ny = wz * ux - wx * uz;
		float nz = wx * uy - wy * ux;

		float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
		if (!(length > 0.0F) || !Float.isFinite(length)) {
			return EnumFacing.UP;
		}
		nx /= length;
		ny /= length;
		nz /= length;

		EnumFacing result = null;
		float best = 0.0F;

		if (ny < 0.0F) {
			if (-ny > best) { best = -ny; result = EnumFacing.DOWN; }
		} else if (ny > best) { best = ny; result = EnumFacing.UP; }

		if (nz < 0.0F) {
			if (-nz > best) { best = -nz; result = EnumFacing.NORTH; }
		} else if (nz > best) { best = nz; result = EnumFacing.SOUTH; }

		if (nx < 0.0F) {
			if (-nx > best) { best = -nx; result = EnumFacing.WEST; }
		} else if (nx > best) { best = nx; result = EnumFacing.EAST; }

		return result == null ? EnumFacing.UP : result;
	}
}
//$ end