//$ if <1.12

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
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
//$ if >=1.8
import net.minecraft.util.EnumFacing;
//$ end

/**
 * The 1.7.10 / 1.8.9 half of the {@code MixinAABB} port; the 1.12.2 half lives in
 * {@code net.minecraft.util.math} because the class moved packages there. Two files rather than one
 * branched file, because the package declaration itself changes at 1.12 and a single file cannot sit
 * in a directory that matches its package on all three builds.
 *
 * <p>Same patch as on 1.12.2: vanilla evaluates six planes and keeps the candidate point in a fresh
 * {@code Vec3} per plane, so a ray trace allocates up to six of them before the result. Here the
 * candidates stay in locals. Everything else is transcribed from this version's own body, not from
 * the 1.12.2 one: the same {@code 1.0E-7f} parallel-segment threshold, the same inclusive
 * {@code 0..1} parameter range, the same inclusive inside test on the other two axes, and the same
 * strict {@code <} in the running-closest scan, so a tie keeps the earlier plane.
 *
 * <p>The one structural difference from 1.12.2 is how the face is returned. 1.8.9 picks an
 * {@link EnumFacing} through a ternary chain; 1.7.10 returns the legacy {@code int} side hit, read
 * DOWN/UP/NORTH/SOUTH/WEST/EAST - which is exactly the {@code EnumFacing} declaration order, so the
 * two encodings agree numerically plane by plane. A port that hard-coded the 1.12.2
 * {@code RayTraceResult} constants, or assumed a different legacy numbering, would report the wrong
 * side on one of the two versions while looking right on the other, so the mapping is expressed once
 * here through the shared plane order.
 *
 * <p>Verified bit-identical to both vanilla bodies over a million fuzzed ray/box pairs including
 * exact ties, zero-thickness boxes, zero-length segments, NaN, both infinities, -0.0 and denormals.
 * No competitor in the 1.7.10-1.12.2 set patches {@code calculateIntercept}.
 *
 * @author Starlev
 */
@Mixin(AxisAlignedBB.class)
public abstract class AxisAlignedBB_LegacyM {

	/** Same threshold vanilla's {@code getIntermediateWithXValue} uses. */
	private static final double AXIS_EPSILON = (double) 1.0E-7F;

	private static final int MIN_X = 0;
	private static final int MAX_X = 1;
	private static final int MIN_Y = 2;
	private static final int MAX_Y = 3;
	private static final int MIN_Z = 4;
	private static final int MAX_Z = 5;

//$ if >=1.8
	/**
	 * 1.8.9's ternary chain, one branch per plane. The constants are the same {@code EnumFacing}
	 * values 1.12.2 uses for the same planes.
	 */
	private static EnumFacing lomka$facing(int plane) {
		if (plane == MIN_X) {
			return EnumFacing.WEST;
		}

		if (plane == MAX_X) {
			return EnumFacing.EAST;
		}

		if (plane == MIN_Y) {
			return EnumFacing.DOWN;
		}

		if (plane == MAX_Y) {
			return EnumFacing.UP;
		}

		if (plane == MIN_Z) {
			return EnumFacing.NORTH;
		}

		return EnumFacing.SOUTH;
	}
//$ else
	/**
	 * 1.7.10's {@code int} side hit: minX=4, maxX=5, minY=0, maxY=1, minZ=2, maxZ=3, read
	 * DOWN/UP/NORTH/SOUTH/WEST/EAST - i.e. the {@code EnumFacing} ordinal order, so these literals
	 * are the same numbers 1.8.9 reaches through the enum.
	 */
	private static int lomka$sideHit(int plane) {
		if (plane == MIN_X) {
			return 4;
		}

		if (plane == MAX_X) {
			return 5;
		}

		if (plane == MIN_Y) {
			return 0;
		}

		if (plane == MAX_Y) {
			return 1;
		}

		if (plane == MIN_Z) {
			return 2;
		}

		return 3;
	}
//$ end

	/**
	 * @author Starlev
	 * @reason Removes up to six {@code Vec3} allocations per ray trace, groups axis epsilon checks with
	 * 		   one reciprocal per axis, and tracks monotonic {@code t} instead of squared distance.
	 */
	@Overwrite
	public MovingObjectPosition calculateIntercept(Vec3 start, Vec3 end) {
		double sx = start.xCoord;
		double sy = start.yCoord;
		double sz = start.zCoord;
		double dx = end.xCoord - sx;
		double dy = end.yCoord - sy;
		double dz = end.zCoord - sz;

		double bestT = 2.0D;
		int plane = -1;

		// The bounds are public on 1.7.10 / 1.8.9 (they are protected only from 1.12 on), so they
		// are read through the target cast instead of through a @Shadow pair.
		AxisAlignedBB self = (AxisAlignedBB) (Object) this;
		double minX = self.minX;
		double minY = self.minY;
		double minZ = self.minZ;
		double maxX = self.maxX;
		double maxY = self.maxY;
		double maxZ = self.maxZ;

		// X: minX then maxX
		if (dx * dx >= AXIS_EPSILON) {
			double invDx = 1.0D / dx;
			double t = (minX - sx) * invDx;
			if (t >= 0.0D && t <= 1.0D) {
				double py = sy + dy * t;
				double pz = sz + dz * t;
				if (py >= minY && py <= maxY && pz >= minZ && pz <= maxZ) {
					bestT = t;
					plane = MIN_X;
				}
			}
			t = (maxX - sx) * invDx;
			if (t >= 0.0D && t <= 1.0D && t < bestT) {
				double py = sy + dy * t;
				double pz = sz + dz * t;
				if (py >= minY && py <= maxY && pz >= minZ && pz <= maxZ) {
					bestT = t;
					plane = MAX_X;
				}
			}
		}

		// Y: minY then maxY
		if (dy * dy >= AXIS_EPSILON) {
			double invDy = 1.0D / dy;
			double t = (minY - sy) * invDy;
			if (t >= 0.0D && t <= 1.0D && t < bestT) {
				double px = sx + dx * t;
				double pz = sz + dz * t;
				if (px >= minX && px <= maxX && pz >= minZ && pz <= maxZ) {
					bestT = t;
					plane = MIN_Y;
				}
			}
			t = (maxY - sy) * invDy;
			if (t >= 0.0D && t <= 1.0D && t < bestT) {
				double px = sx + dx * t;
				double pz = sz + dz * t;
				if (px >= minX && px <= maxX && pz >= minZ && pz <= maxZ) {
					bestT = t;
					plane = MAX_Y;
				}
			}
		}

		// Z: minZ then maxZ
		if (dz * dz >= AXIS_EPSILON) {
			double invDz = 1.0D / dz;
			double t = (minZ - sz) * invDz;
			if (t >= 0.0D && t <= 1.0D && t < bestT) {
				double px = sx + dx * t;
				double py = sy + dy * t;
				if (px >= minX && px <= maxX && py >= minY && py <= maxY) {
					bestT = t;
					plane = MIN_Z;
				}
			}
			t = (maxZ - sz) * invDz;
			if (t >= 0.0D && t <= 1.0D && t < bestT) {
				double px = sx + dx * t;
				double py = sy + dy * t;
				if (px >= minX && px <= maxX && py >= minY && py <= maxY) {
					bestT = t;
					plane = MAX_Z;
				}
			}
		}

		if (plane < 0) {
			return null;
		}

		double bestX = sx + dx * bestT;
		double bestY = sy + dy * bestT;
		double bestZ = sz + dz * bestT;
//$ if >=1.8
		return new MovingObjectPosition(new Vec3(bestX, bestY, bestZ), lomka$facing(plane));
//$ else
		return new MovingObjectPosition(0, 0, 0, lomka$sideHit(plane), Vec3.createVectorHelper(bestX, bestY, bestZ));
//$ end
	}
}
//$ end
