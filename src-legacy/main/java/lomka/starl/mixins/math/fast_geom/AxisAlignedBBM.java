//$ if >=1.12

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

package lomka.starl.mixins.math.fast_geom;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;

/**
 * Port of {@code MixinAABB} to 1.12.2. The modern patch targets {@code AABB#clip}, which does
 * not exist here; the equivalent hot method is {@code calculateIntercept}, and it is the more
 * allocation-heavy of the two - vanilla allocates one {@code Vec3d} per plane it tests, so up
 * to six per ray trace, plus the {@code Vec3d} each {@code getIntermediateWithXValue} call
 * makes internally.
 *
 * The candidate points are therefore computed into locals. Everything else is a transcription:
 * the parallel-segment threshold, the inclusive {@code 0..1} parameter range, the inclusive
 * inside test on the other two axes, and the strict {@code <} of {@code isClosest} - so ties
 * keep the earlier face, which is what the WEST/EAST/DOWN/UP/NORTH/SOUTH order in vanilla
 * relies on.
 */
@Mixin(AxisAlignedBB.class)
public abstract class AxisAlignedBBM {

	/** Same threshold vanilla's {@code getIntermediateWithXValue} uses. */
	private static final double AXIS_EPSILON = (double) 1.0E-7F;

	@Shadow protected double minX;
	@Shadow protected double minY;
	@Shadow protected double minZ;
	@Shadow protected double maxX;
	@Shadow protected double maxY;
	@Shadow protected double maxZ;

	/**
	 * @author Starlev
	 * @reason Removes up to six {@code Vec3d} allocations per ray trace, groups axis epsilon checks with
	 * 		   one reciprocal per axis, and tracks monotonic {@code t} instead of squared distance.
	 */
	@Overwrite
	public RayTraceResult calculateIntercept(Vec3d start, Vec3d end) {
		double sx = start.x;
		double sy = start.y;
		double sz = start.z;
		double dx = end.x - sx;
		double dy = end.y - sy;
		double dz = end.z - sz;

		double bestT = 2.0D;
		EnumFacing bestFacing = null;

		double minX = this.minX;
		double minY = this.minY;
		double minZ = this.minZ;
		double maxX = this.maxX;
		double maxY = this.maxY;
		double maxZ = this.maxZ;

		// X: WEST then EAST
		if (dx * dx >= AXIS_EPSILON) {
			double invDx = 1.0D / dx;
			double t = (minX - sx) * invDx;
			if (t >= 0.0D && t <= 1.0D) {
				double py = sy + dy * t;
				double pz = sz + dz * t;
				if (py >= minY && py <= maxY && pz >= minZ && pz <= maxZ) {
					bestT = t;
					bestFacing = EnumFacing.WEST;
				}
			}
			t = (maxX - sx) * invDx;
			if (t >= 0.0D && t <= 1.0D && t < bestT) {
				double py = sy + dy * t;
				double pz = sz + dz * t;
				if (py >= minY && py <= maxY && pz >= minZ && pz <= maxZ) {
					bestT = t;
					bestFacing = EnumFacing.EAST;
				}
			}
		}

		// Y: DOWN then UP
		if (dy * dy >= AXIS_EPSILON) {
			double invDy = 1.0D / dy;
			double t = (minY - sy) * invDy;
			if (t >= 0.0D && t <= 1.0D && t < bestT) {
				double px = sx + dx * t;
				double pz = sz + dz * t;
				if (px >= minX && px <= maxX && pz >= minZ && pz <= maxZ) {
					bestT = t;
					bestFacing = EnumFacing.DOWN;
				}
			}
			t = (maxY - sy) * invDy;
			if (t >= 0.0D && t <= 1.0D && t < bestT) {
				double px = sx + dx * t;
				double pz = sz + dz * t;
				if (px >= minX && px <= maxX && pz >= minZ && pz <= maxZ) {
					bestT = t;
					bestFacing = EnumFacing.UP;
				}
			}
		}

		// Z: NORTH then SOUTH
		if (dz * dz >= AXIS_EPSILON) {
			double invDz = 1.0D / dz;
			double t = (minZ - sz) * invDz;
			if (t >= 0.0D && t <= 1.0D && t < bestT) {
				double px = sx + dx * t;
				double py = sy + dy * t;
				if (px >= minX && px <= maxX && py >= minY && py <= maxY) {
					bestT = t;
					bestFacing = EnumFacing.NORTH;
				}
			}
			t = (maxZ - sz) * invDz;
			if (t >= 0.0D && t <= 1.0D && t < bestT) {
				double px = sx + dx * t;
				double py = sy + dy * t;
				if (px >= minX && px <= maxX && py >= minY && py <= maxY) {
					bestT = t;
					bestFacing = EnumFacing.SOUTH;
				}
			}
		}

		return bestFacing != null
			? new RayTraceResult(new Vec3d(sx + dx * bestT, sy + dy * bestT, sz + dz * bestT), bestFacing)
			: null;
	}
}
//$ end
