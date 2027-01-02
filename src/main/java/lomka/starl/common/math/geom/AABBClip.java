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

package lomka.starl.common.math.geom;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Pure static ray-box clipping helpers extracted from {@code AABBM}. */
public final class AABBClip {

    public static final double EPS = 1.0E-7D;

    private AABBClip() {}

    //? if >=1.21.4 {
    public static boolean collidedAlongVectorSlow(
        double minX, double minY, double minZ,
        double maxX, double maxY, double maxZ,
        Vec3 vec3, List<AABB> list
    ) {
        double halfX = (maxX - minX) * 0.5D;
        double halfY = (maxY - minY) * 0.5D;
        double halfZ = (maxZ - minZ) * 0.5D;

        double cx = minX + halfX;
        double cy = minY + halfY;
        double cz = minZ + halfZ;

        double ex = cx + vec3.x;
        double ey = cy + vec3.y;
        double ez = cz + vec3.z;

        double dx = ex - cx;
        double dy = ey - cy;
        double dz = ez - cz;

        double hx = halfX - EPS;
        double hy = halfY - EPS;
        double hz = halfZ - EPS;

        boolean negHx = hx < 0.0D;
        boolean negHy = hy < 0.0D;
        boolean negHz = hz < 0.0D;

        double rayMinX, rayMaxX;
        if (dx >= 0.0D) { rayMinX = cx; rayMaxX = ex; } else { rayMinX = ex; rayMaxX = cx; }
        double rayMinY, rayMaxY;
        if (dy >= 0.0D) { rayMinY = cy; rayMaxY = ey; } else { rayMinY = ey; rayMaxY = cy; }
        double rayMinZ, rayMaxZ;
        if (dz >= 0.0D) { rayMinZ = cz; rayMaxZ = ez; } else { rayMinZ = ez; rayMaxZ = cz; }

        for (AABB box : list) {
            double bMinX = box.minX - hx;
            double bMaxX = box.maxX + hx;
            if (negHx && bMinX > bMaxX) { double tmp = bMinX; bMinX = bMaxX; bMaxX = tmp; }
            if (rayMaxX < bMinX - EPS || rayMinX > bMaxX + EPS) continue;

            double bMinY = box.minY - hy;
            double bMaxY = box.maxY + hy;
            if (negHy && bMinY > bMaxY) { double tmp = bMinY; bMinY = bMaxY; bMaxY = tmp; }
            if (rayMaxY < bMinY - EPS || rayMinY > bMaxY + EPS) continue;

            double bMinZ = box.minZ - hz;
            double bMaxZ = box.maxZ + hz;
            if (negHz && bMinZ > bMaxZ) { double tmp = bMinZ; bMinZ = bMaxZ; bMaxZ = tmp; }
            if (rayMaxZ < bMinZ - EPS || rayMinZ > bMaxZ + EPS) continue;

            if ((ex >= bMinX && ex < bMaxX && ey >= bMinY && ey < bMaxY && ez >= bMinZ && ez < bMaxZ)
                || (cx >= bMinX && cx < bMaxX && cy >= bMinY && cy < bMaxY && cz >= bMinZ && cz < bMaxZ)
                || clipHitOnly(bMinX, bMinY, bMinZ, bMaxX, bMaxY, bMaxZ, cx, cy, cz, dx, dy, dz)) {
                return true;
            }
        }
        return false;
    }

    public static boolean clipHitOnly(
        double minX, double minY, double minZ,
        double maxX, double maxY, double maxZ,
        double cx, double cy, double cz,
        double dx, double dy, double dz
    ) {
        double absDx = Math.abs(dx);
        if (absDx > EPS) {
            double delta = dx > 0.0D ? (minX - cx) : (cx - maxX);
            if (delta > 0.0D && delta < absDx) {
                double t = delta / absDx;
                if (t > 0.0D && t < 1.0D) {
                    double y = cy + t * dy;
                    if (y > minY - EPS && y < maxY + EPS) {
                        double z = cz + t * dz;
                        if (z > minZ - EPS && z < maxZ + EPS) {
                            return true;
                        }
                    }
                }
            }
        }

        double absDy = Math.abs(dy);
        if (absDy > EPS) {
            double delta = dy > 0.0D ? (minY - cy) : (cy - maxY);
            if (delta > 0.0D && delta < absDy) {
                double t = delta / absDy;
                if (t > 0.0D && t < 1.0D) {
                    double z = cz + t * dz;
                    if (z > minZ - EPS && z < maxZ + EPS) {
                        double x = cx + t * dx;
                        if (x > minX - EPS && x < maxX + EPS) {
                            return true;
                        }
                    }
                }
            }
        }

        double absDz = Math.abs(dz);
        if (absDz > EPS) {
            double delta = dz > 0.0D ? (minZ - cz) : (cz - maxZ);
            if (delta > 0.0D && delta < absDz) {
                double t = delta / absDz;
                if (t > 0.0D && t < 1.0D) {
                    double x = cx + t * dx;
                    if (x > minX - EPS && x < maxX + EPS) {
                        double y = cy + t * dy;
                        if (y > minY - EPS && y < maxY + EPS) {
                            return true;
                        }
                    }
                }
            }
        }

        return false;
    }
    //? }

    public static @Nullable BlockHitResult clipSingle(AABB aabb, Vec3 from, Vec3 to, BlockPos blockpos) {
        double fx = from.x;
        double fy = from.y;
        double fz = from.z;
        double dx = to.x - fx;
        double dy = to.y - fy;
        double dz = to.z - fz;
        double ox = fx - blockpos.getX();
        double oy = fy - blockpos.getY();
        double oz = fz - blockpos.getZ();
        double bestT = 1.0D;
        Direction bestDir = null;

        if (dx > EPS) {
            double t = (aabb.minX - ox) / dx;
            if (0.0D < t && t < bestT) {
                double y = oy + t * dy;
                if (y > aabb.minY - EPS && y < aabb.maxY + EPS) {
                    double z = oz + t * dz;
                    if (z > aabb.minZ - EPS && z < aabb.maxZ + EPS) {
                        bestT = t;
                        bestDir = Direction.WEST;
                    }
                }
            }
        } else if (dx < -EPS) {
            double t = (aabb.maxX - ox) / dx;
            if (0.0D < t && t < bestT) {
                double y = oy + t * dy;
                if (y > aabb.minY - EPS && y < aabb.maxY + EPS) {
                    double z = oz + t * dz;
                    if (z > aabb.minZ - EPS && z < aabb.maxZ + EPS) {
                        bestT = t;
                        bestDir = Direction.EAST;
                    }
                }
            }
        }

        if (dy > EPS) {
            double t = (aabb.minY - oy) / dy;
            if (0.0D < t && t < bestT) {
                double z = oz + t * dz;
                if (z > aabb.minZ - EPS && z < aabb.maxZ + EPS) {
                    double x = ox + t * dx;
                    if (x > aabb.minX - EPS && x < aabb.maxX + EPS) {
                        bestT = t;
                        bestDir = Direction.DOWN;
                    }
                }
            }
        } else if (dy < -EPS) {
            double t = (aabb.maxY - oy) / dy;
            if (0.0D < t && t < bestT) {
                double z = oz + t * dz;
                if (z > aabb.minZ - EPS && z < aabb.maxZ + EPS) {
                    double x = ox + t * dx;
                    if (x > aabb.minX - EPS && x < aabb.maxX + EPS) {
                        bestT = t;
                        bestDir = Direction.UP;
                    }
                }
            }
        }

        if (dz > EPS) {
            double t = (aabb.minZ - oz) / dz;
            if (0.0D < t && t < bestT) {
                double x = ox + t * dx;
                if (x > aabb.minX - EPS && x < aabb.maxX + EPS) {
                    double y = oy + t * dy;
                    if (y > aabb.minY - EPS && y < aabb.maxY + EPS) {
                        bestT = t;
                        bestDir = Direction.NORTH;
                    }
                }
            }
        } else if (dz < -EPS) {
            double t = (aabb.maxZ - oz) / dz;
            if (0.0D < t && t < bestT) {
                double x = ox + t * dx;
                if (x > aabb.minX - EPS && x < aabb.maxX + EPS) {
                    double y = oy + t * dy;
                    if (y > aabb.minY - EPS && y < aabb.maxY + EPS) {
                        bestT = t;
                        bestDir = Direction.SOUTH;
                    }
                }
            }
        }

        if (bestDir == null) {
            return null;
        }
        return new BlockHitResult(new Vec3(fx + bestT * dx, fy + bestT * dy, fz + bestT * dz), bestDir, blockpos, false);
    }

    public static @Nullable BlockHitResult clipList(List<AABB> list, int size, Vec3 from, Vec3 to, BlockPos blockpos) {
        double fx = from.x;
        double fy = from.y;
        double fz = from.z;
        double dx = to.x - fx;
        double dy = to.y - fy;
        double dz = to.z - fz;

        boolean testX = Math.abs(dx) > EPS;
        boolean testY = Math.abs(dy) > EPS;
        boolean testZ = Math.abs(dz) > EPS;
        if (!testX && !testY && !testZ) {
            return null;
        }

        boolean posX = dx > 0.0D;
        boolean posY = dy > 0.0D;
        boolean posZ = dz > 0.0D;

        // IEEE-754: x * 0.0D yields +-0.0D or NaN, so (t > 0.0D) is always false when axis is skipped.
        double invDx = testX ? 1.0D / dx : 0.0D;
        double invDy = testY ? 1.0D / dy : 0.0D;
        double invDz = testZ ? 1.0D / dz : 0.0D;

        Direction dirX = posX ? Direction.WEST : Direction.EAST;
        Direction dirY = posY ? Direction.DOWN : Direction.UP;
        Direction dirZ = posZ ? Direction.NORTH : Direction.SOUTH;

        double ox = fx - blockpos.getX();
        double oy = fy - blockpos.getY();
        double oz = fz - blockpos.getZ();

        double bestT = 1.0D;
        Direction bestDir = null;

        for (int i = 0; i < size; i++) {
            AABB aabb = list.get(i);

            double t = ((posX ? aabb.minX : aabb.maxX) - ox) * invDx;
            if (t > 0.0D && t < bestT) {
                double y = oy + t * dy;
                if (y > aabb.minY - EPS && y < aabb.maxY + EPS) {
                    double z = oz + t * dz;
                    if (z > aabb.minZ - EPS && z < aabb.maxZ + EPS) {
                        bestT = t;
                        bestDir = dirX;
                    }
                }
            }

            t = ((posY ? aabb.minY : aabb.maxY) - oy) * invDy;
            if (t > 0.0D && t < bestT) {
                double z = oz + t * dz;
                if (z > aabb.minZ - EPS && z < aabb.maxZ + EPS) {
                    double x = ox + t * dx;
                    if (x > aabb.minX - EPS && x < aabb.maxX + EPS) {
                        bestT = t;
                        bestDir = dirY;
                    }
                }
            }

            t = ((posZ ? aabb.minZ : aabb.maxZ) - oz) * invDz;
            if (t > 0.0D && t < bestT) {
                double x = ox + t * dx;
                if (x > aabb.minX - EPS && x < aabb.maxX + EPS) {
                    double y = oy + t * dy;
                    if (y > aabb.minY - EPS && y < aabb.maxY + EPS) {
                        bestT = t;
                        bestDir = dirZ;
                    }
                }
            }
        }

        if (bestDir == null) {
            return null;
        }
        return new BlockHitResult(new Vec3(fx + bestT * dx, fy + bestT * dy, fz + bestT * dz), bestDir, blockpos, false);
    }

    public static @Nullable BlockHitResult clipIterable(Iterable<AABB> iterable, Vec3 from, Vec3 to, BlockPos blockpos) {
        double fx = from.x;
        double fy = from.y;
        double fz = from.z;
        double dx = to.x - fx;
        double dy = to.y - fy;
        double dz = to.z - fz;

        boolean testX = Math.abs(dx) > EPS;
        boolean testY = Math.abs(dy) > EPS;
        boolean testZ = Math.abs(dz) > EPS;
        if (!testX && !testY && !testZ) {
            return null;
        }

        boolean posX = dx > 0.0D;
        boolean posY = dy > 0.0D;
        boolean posZ = dz > 0.0D;

        double invDx = testX ? 1.0D / dx : 0.0D;
        double invDy = testY ? 1.0D / dy : 0.0D;
        double invDz = testZ ? 1.0D / dz : 0.0D;

        Direction dirX = posX ? Direction.WEST : Direction.EAST;
        Direction dirY = posY ? Direction.DOWN : Direction.UP;
        Direction dirZ = posZ ? Direction.NORTH : Direction.SOUTH;

        double ox = fx - blockpos.getX();
        double oy = fy - blockpos.getY();
        double oz = fz - blockpos.getZ();

        double bestT = 1.0D;
        Direction bestDir = null;

        for (AABB aabb : iterable) {
            double t = ((posX ? aabb.minX : aabb.maxX) - ox) * invDx;
            if (t > 0.0D && t < bestT) {
                double y = oy + t * dy;
                if (y > aabb.minY - EPS && y < aabb.maxY + EPS) {
                    double z = oz + t * dz;
                    if (z > aabb.minZ - EPS && z < aabb.maxZ + EPS) {
                        bestT = t;
                        bestDir = dirX;
                    }
                }
            }

            t = ((posY ? aabb.minY : aabb.maxY) - oy) * invDy;
            if (t > 0.0D && t < bestT) {
                double z = oz + t * dz;
                if (z > aabb.minZ - EPS && z < aabb.maxZ + EPS) {
                    double x = ox + t * dx;
                    if (x > aabb.minX - EPS && x < aabb.maxX + EPS) {
                        bestT = t;
                        bestDir = dirY;
                    }
                }
            }

            t = ((posZ ? aabb.minZ : aabb.maxZ) - oz) * invDz;
            if (t > 0.0D && t < bestT) {
                double x = ox + t * dx;
                if (x > aabb.minX - EPS && x < aabb.maxX + EPS) {
                    double y = oy + t * dy;
                    if (y > aabb.minY - EPS && y < aabb.maxY + EPS) {
                        bestT = t;
                        bestDir = dirZ;
                    }
                }
            }
        }

        if (bestDir == null) {
            return null;
        }
        return new BlockHitResult(new Vec3(fx + bestT * dx, fy + bestT * dy, fz + bestT * dz), bestDir, blockpos, false);
    }
}
