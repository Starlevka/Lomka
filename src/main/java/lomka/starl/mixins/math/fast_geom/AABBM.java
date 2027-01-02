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

import java.util.List;
import java.util.RandomAccess;
import lomka.starl.common.math.geom.AABBClip;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
//? if >=1.21.4 {
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
//? }

@Mixin(AABB.class)
public class AABBM {

    //? if >=1.21.4 {
    @Shadow @Final public double minX;
    @Shadow @Final public double minY;
    @Shadow @Final public double minZ;
    @Shadow @Final public double maxX;
    @Shadow @Final public double maxY;
    @Shadow @Final public double maxZ;
    //? }

    /**
     * @author Starlev
     * @reason Avoid double[1], Iterator, and AABB.move() allocations; shift ray once; keep direct checks for 1-box lists and precomputed reciprocals for multi-box shapes.
     */
    @Overwrite
    @SuppressWarnings("unchecked")
    public static @Nullable BlockHitResult clip(Iterable<AABB> iterable, Vec3 from, Vec3 to, BlockPos blockpos) {
        if (iterable instanceof RandomAccess && iterable instanceof List) {
            List<AABB> list = (List<AABB>) iterable;
            int size = list.size();
            if (size == 0) {
                return null;
            }
            if (size == 1) {
                return AABBClip.clipSingle(list.get(0), from, to, blockpos);
            }
            return AABBClip.clipList(list, size, from, to, blockpos);
        }
        return AABBClip.clipIterable(iterable, from, to, blockpos);
    }

    //? if >=1.21.4 {
    /**
     * @author Starlev
     * @reason Zero allocations (no Vec3, AABB, double[], Optional, Iterator), hoisted half-extents and ray bounds, per-axis early rejection, early return on first face hit.
     */
    @Overwrite
    public boolean collidedAlongVector(Vec3 vec3, List<AABB> list) {
        if (list.isEmpty()) {
            return false;
        }
        if (!(list instanceof RandomAccess)) {
            return AABBClip.collidedAlongVectorSlow(
                this.minX, this.minY, this.minZ,
                this.maxX, this.maxY, this.maxZ,
                vec3, list
            );
        }

        double halfX = (this.maxX - this.minX) * 0.5D;
        double halfY = (this.maxY - this.minY) * 0.5D;
        double halfZ = (this.maxZ - this.minZ) * 0.5D;

        double cx = this.minX + halfX;
        double cy = this.minY + halfY;
        double cz = this.minZ + halfZ;

        double ex = cx + vec3.x;
        double ey = cy + vec3.y;
        double ez = cz + vec3.z;

        double dx = ex - cx;
        double dy = ey - cy;
        double dz = ez - cz;

        double hx = halfX - AABBClip.EPS;
        double hy = halfY - AABBClip.EPS;
        double hz = halfZ - AABBClip.EPS;

        boolean negHx = hx < 0.0D;
        boolean negHy = hy < 0.0D;
        boolean negHz = hz < 0.0D;

        double rayMinX, rayMaxX;
        if (dx >= 0.0D) { rayMinX = cx; rayMaxX = ex; } else { rayMinX = ex; rayMaxX = cx; }
        double rayMinY, rayMaxY;
        if (dy >= 0.0D) { rayMinY = cy; rayMaxY = ey; } else { rayMinY = ey; rayMaxY = cy; }
        double rayMinZ, rayMaxZ;
        if (dz >= 0.0D) { rayMinZ = cz; rayMaxZ = ez; } else { rayMinZ = ez; rayMaxZ = cz; }

        for (int i = 0, size = list.size(); i < size; i++) {
            AABB box = list.get(i);

            double bMinX = box.minX - hx;
            double bMaxX = box.maxX + hx;
            if (negHx && bMinX > bMaxX) { double tmp = bMinX; bMinX = bMaxX; bMaxX = tmp; }
            if (rayMaxX < bMinX - AABBClip.EPS || rayMinX > bMaxX + AABBClip.EPS) {
                continue;
            }

            double bMinY = box.minY - hy;
            double bMaxY = box.maxY + hy;
            if (negHy && bMinY > bMaxY) { double tmp = bMinY; bMinY = bMaxY; bMaxY = tmp; }
            if (rayMaxY < bMinY - AABBClip.EPS || rayMinY > bMaxY + AABBClip.EPS) {
                continue;
            }

            double bMinZ = box.minZ - hz;
            double bMaxZ = box.maxZ + hz;
            if (negHz && bMinZ > bMaxZ) { double tmp = bMinZ; bMinZ = bMaxZ; bMaxZ = tmp; }
            if (rayMaxZ < bMinZ - AABBClip.EPS || rayMinZ > bMaxZ + AABBClip.EPS) {
                continue;
            }

            if ((ex >= bMinX && ex < bMaxX && ey >= bMinY && ey < bMaxY && ez >= bMinZ && ez < bMaxZ)
                || (cx >= bMinX && cx < bMaxX && cy >= bMinY && cy < bMaxY && cz >= bMinZ && cz < bMaxZ)
                || AABBClip.clipHitOnly(bMinX, bMinY, bMinZ, bMaxX, bMaxY, bMaxZ, cx, cy, cz, dx, dy, dz)) {
                return true;
            }
        }
        return false;
    }
    //? }
}
