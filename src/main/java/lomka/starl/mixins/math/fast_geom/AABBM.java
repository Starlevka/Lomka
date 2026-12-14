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

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(AABB.class)
public class AABBM {

    /**
     * @author Starlev
     * @reason Avoid double[1] allocation, getDirection indirection, and per-iteration AABB.move() allocations by testing shifted.
     */
    @Overwrite
    public static @Nullable BlockHitResult clip(Iterable<AABB> iterable, Vec3 vec3, Vec3 vec31, BlockPos blockpos) {
        double d0 = vec31.x - vec3.x;
        double d1 = vec31.y - vec3.y;
        double d2 = vec31.z - vec3.z;
        double bestT = 1.0D;
        Direction bestDir = null;
        int bx = blockpos.getX();
        int by = blockpos.getY();
        int bz = blockpos.getZ();

        for (AABB aabb : iterable) {
            double d3 = aabb.minX + (double) bx;
            double d4 = aabb.minY + (double) by;
            double d5 = aabb.minZ + (double) bz;
            double d6 = aabb.maxX + (double) bx;
            double d7 = aabb.maxY + (double) by;
            double d8 = aabb.maxZ + (double) bz;

            if (d0 > 1.0E-7D) {
                double t2 = (d3 - vec3.x) / d0;
                if (0.0D < t2 && t2 < bestT) {
                    double y = vec3.y + t2 * d1;
                    double z = vec3.z + t2 * d2;
                    if (y > d4 - 1.0E-7D && y < d7 + 1.0E-7D && z > d5 - 1.0E-7D && z < d8 + 1.0E-7D) {
                        bestT = t2;
                        bestDir = Direction.WEST;
                    }
                }
            } else if (d0 < -1.0E-7D) {
                double t2 = (d6 - vec3.x) / d0;
                if (0.0D < t2 && t2 < bestT) {
                    double y = vec3.y + t2 * d1;
                    double z = vec3.z + t2 * d2;
                    if (y > d4 - 1.0E-7D && y < d7 + 1.0E-7D && z > d5 - 1.0E-7D && z < d8 + 1.0E-7D) {
                        bestT = t2;
                        bestDir = Direction.EAST;
                    }
                }
            }

            if (d1 > 1.0E-7D) {
                double t2 = (d4 - vec3.y) / d1;
                if (0.0D < t2 && t2 < bestT) {
                    double z = vec3.z + t2 * d2;
                    double x = vec3.x + t2 * d0;
                    if (z > d5 - 1.0E-7D && z < d8 + 1.0E-7D && x > d3 - 1.0E-7D && x < d6 + 1.0E-7D) {
                        bestT = t2;
                        bestDir = Direction.DOWN;
                    }
                }
            } else if (d1 < -1.0E-7D) {
                double t2 = (d7 - vec3.y) / d1;
                if (0.0D < t2 && t2 < bestT) {
                    double z = vec3.z + t2 * d2;
                    double x = vec3.x + t2 * d0;
                    if (z > d5 - 1.0E-7D && z < d8 + 1.0E-7D && x > d3 - 1.0E-7D && x < d6 + 1.0E-7D) {
                        bestT = t2;
                        bestDir = Direction.UP;
                    }
                }
            }

            if (d2 > 1.0E-7D) {
                double t2 = (d5 - vec3.z) / d2;
                if (0.0D < t2 && t2 < bestT) {
                    double x = vec3.x + t2 * d0;
                    double y = vec3.y + t2 * d1;
                    if (x > d3 - 1.0E-7D && x < d6 + 1.0E-7D && y > d4 - 1.0E-7D && y < d7 + 1.0E-7D) {
                        bestT = t2;
                        bestDir = Direction.NORTH;
                    }
                }
            } else if (d2 < -1.0E-7D) {
                double t2 = (d8 - vec3.z) / d2;
                if (0.0D < t2 && t2 < bestT) {
                    double x = vec3.x + t2 * d0;
                    double y = vec3.y + t2 * d1;
                    if (x > d3 - 1.0E-7D && x < d6 + 1.0E-7D && y > d4 - 1.0E-7D && y < d7 + 1.0E-7D) {
                        bestT = t2;
                        bestDir = Direction.SOUTH;
                    }
                }
            }
        }

        if (bestDir == null) {
            return null;
        }
        return new BlockHitResult(vec3.add(bestT * d0, bestT * d1, bestT * d2), bestDir, blockpos, false);
    }
}
