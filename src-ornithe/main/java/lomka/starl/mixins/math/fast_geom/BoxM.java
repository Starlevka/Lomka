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
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.HitResult;

/**
 * Port of the {@code MixinAABB} ray-trace patch. Feather names the class {@code Box} and gives it
 * the modern {@code clip(Vec3d, Vec3d)} entry point returning {@code HitResult}.
 *
 * The candidate points are computed into locals. Everything else is a transcription: the
 * parallel-segment threshold, the inclusive {@code 0..1} parameter range, the inclusive
 * inside test on the other two axes, and the strict {@code <} of the running-closest scan - so ties
 * keep the earlier face, which is what the WEST/EAST/DOWN/UP/NORTH/SOUTH order in vanilla
 * relies on.
 *
 * The bounds are public on the target, so they are read through the target cast rather than
 * shadowed: a shadow of a final field would need a {@code @Final} declaration and buys nothing
 * that a cast does not already give.
 */
@Mixin(Box.class)
public abstract class BoxM {

	/** Same threshold vanilla's per-axis helper uses. */
	private static final double AXIS_EPSILON = (double) 1.0E-7F;

	/**
	 * @author Starlev
	 * @reason Removes up to six {@code Vec3d} allocations per ray trace, groups axis epsilon checks with
	 * 		   one reciprocal per axis, and tracks monotonic {@code t} instead of squared distance.
	 */
	@Overwrite
	public HitResult clip(Vec3d start, Vec3d end) {
		Box self = (Box) (Object) this;

		double minX = self.minX;
		double minY = self.minY;
		double minZ = self.minZ;
		double maxX = self.maxX;
		double maxY = self.maxY;
		double maxZ = self.maxZ;

		double sx = start.x;
		double sy = start.y;
		double sz = start.z;
		double dx = end.x - sx;
		double dy = end.y - sy;
		double dz = end.z - sz;

		double bestT = 2.0D;
		Direction bestFacing = null;

		// X: WEST then EAST
		if (dx * dx >= AXIS_EPSILON) {
			double invDx = 1.0D / dx;
			double t = (minX - sx) * invDx;
			if (t >= 0.0D && t <= 1.0D) {
				double py = sy + dy * t;
				double pz = sz + dz * t;
				if (py >= minY && py <= maxY && pz >= minZ && pz <= maxZ) {
					bestT = t;
					bestFacing = Direction.WEST;
				}
			}
			t = (maxX - sx) * invDx;
			if (t >= 0.0D && t <= 1.0D && t < bestT) {
				double py = sy + dy * t;
				double pz = sz + dz * t;
				if (py >= minY && py <= maxY && pz >= minZ && pz <= maxZ) {
					bestT = t;
					bestFacing = Direction.EAST;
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
					bestFacing = Direction.DOWN;
				}
			}
			t = (maxY - sy) * invDy;
			if (t >= 0.0D && t <= 1.0D && t < bestT) {
				double px = sx + dx * t;
				double pz = sz + dz * t;
				if (px >= minX && px <= maxX && pz >= minZ && pz <= maxZ) {
					bestT = t;
					bestFacing = Direction.UP;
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
					bestFacing = Direction.NORTH;
				}
			}
			t = (maxZ - sz) * invDz;
			if (t >= 0.0D && t <= 1.0D && t < bestT) {
				double px = sx + dx * t;
				double py = sy + dy * t;
				if (px >= minX && px <= maxX && py >= minY && py <= maxY) {
					bestT = t;
					bestFacing = Direction.SOUTH;
				}
			}
		}

		if (bestFacing == null) {
			return null;
		}
		double bestX = sx + dx * bestT;
		double bestY = sy + dy * bestT;
		double bestZ = sz + dz * bestT;

//$ if >=1.8
		return new HitResult(new Vec3d(bestX, bestY, bestZ), bestFacing);
//$ else
		// 1.7.10 Direction declares EAST(4) before WEST(5), whereas Box#clip returns 4 for minX
		// (WEST) and 5 for maxX (EAST). Map X faces explicitly so hit sides match vanilla.
		int side = bestFacing == Direction.WEST ? 4 : (bestFacing == Direction.EAST ? 5 : bestFacing.ordinal());
		return new HitResult(0, 0, 0, side, lomka$vec(bestX, bestY, bestZ));
//$ end
	}

//$ if >=1.8
//$ else
	// 1.7.10 keeps the three-argument constructor protected and exposes a factory instead; the
	// public constructor only exists from 1.8 on.
	private static Vec3d lomka$vec(double x, double y, double z) {
		return Vec3d.of(x, y, z);
	}
//$ end
}
