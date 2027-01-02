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

//? if >=1.21.9 {
package lomka.starl.common.world.collisions;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter.BlockStepVisitor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BlockStepSweep {

    private static final double MIN_STEP_LEN_SQR = (double) Mth.square(1.0E-5F);
    private static final double FACE_EPS = 1.0E-7D;
    private static final double CELL_EPS = 9.999999747378752E-6D;

    private static final ThreadLocal<CursorState> CURSOR_STATE = ThreadLocal.withInitial(CursorState::new);

    private static final class CursorState {
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        final LongOpenHashSet visited = new LongOpenHashSet(64);
        boolean inUse;
    }

    private BlockStepSweep() {}

    /** Head sweep over the box translated by -travel, then the DDA along the travel vector, then the tail sweep over the box itself. */
    public static boolean forEachBlockIntersectedBetween(Vec3 from, Vec3 to, AABB aabb, BlockStepVisitor visitor) {
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;

        if (dx * dx + dy * dy + dz * dz < MIN_STEP_LEN_SQR) {
            return lomka$visitIdle(aabb, visitor);
        }

        double ndx = dx * -1.0D;
        double ndy = dy * -1.0D;
        double ndz = dz * -1.0D;
        int fMinX = Mth.floor(aabb.minX + ndx), fMinY = Mth.floor(aabb.minY + ndy), fMinZ = Mth.floor(aabb.minZ + ndz);
        int fMaxX = Mth.floor(aabb.maxX + ndx), fMaxY = Mth.floor(aabb.maxY + ndy), fMaxZ = Mth.floor(aabb.maxZ + ndz);
        int tMinX = Mth.floor(aabb.minX), tMinY = Mth.floor(aabb.minY), tMinZ = Mth.floor(aabb.minZ);
        int tMaxX = Mth.floor(aabb.maxX), tMaxY = Mth.floor(aabb.maxY), tMaxZ = Mth.floor(aabb.maxZ);

        // When translated start and end voxel bounds match, every point along the segment stays inside fMin..fMax,
        // so step 0 visits the entire block set without touching DDA or deduplication storage.
        if (fMinX == tMinX && fMinY == tMinY && fMinZ == tMinZ
                && fMaxX == tMaxX && fMaxY == tMaxY && fMaxZ == tMaxZ) {
            return lomka$walkBoxNoSet(fMinX, fMinY, fMinZ, fMaxX, fMaxY, fMaxZ, dx, dy, dz,
                    new BlockPos.MutableBlockPos(), visitor, 0);
        }

        double boxX = aabb.getXsize(), boxY = aabb.getYsize(), boxZ = aabb.getZsize();
        double absX = Math.abs(dx), absY = Math.abs(dy), absZ = Math.abs(dz);
        int signX = dx >= 0.0D ? 1 : -1, signY = dy >= 0.0D ? 1 : -1, signZ = dz >= 0.0D ? 1 : -1;
        int cornerX, cornerY, cornerZ;
        if (absX <= absY && absX <= absZ) {
            cornerX = -signX; cornerY = -signZ; cornerZ = signY;
        } else if (absY <= absZ) {
            cornerX = signZ; cornerY = -signY; cornerZ = -signX;
        } else {
            cornerX = -signY; cornerY = signX; cornerZ = -signZ;
        }

        double atX = Mth.lerp(0.5D, aabb.minX, aabb.maxX) + boxX * 0.5D * cornerX;
        double atY = Mth.lerp(0.5D, aabb.minY, aabb.maxY) + boxY * 0.5D * cornerY;
        double atZ = Mth.lerp(0.5D, aabb.minZ, aabb.maxZ) + boxZ * 0.5D * cornerZ;
        double fromX = atX - dx, fromY = atY - dy, fromZ = atZ - dz;
        int cellX = Mth.floor(fromX), cellY = Mth.floor(fromY), cellZ = Mth.floor(fromZ);
        int stepX = Mth.sign(dx), stepY = Mth.sign(dy), stepZ = Mth.sign(dz);
        double tDeltaX = stepX == 0 ? Double.MAX_VALUE : (double) stepX / dx;
        double tDeltaY = stepY == 0 ? Double.MAX_VALUE : (double) stepY / dy;
        double tDeltaZ = stepZ == 0 ? Double.MAX_VALUE : (double) stepZ / dz;
        double tX = tDeltaX * (stepX > 0 ? 1.0D - Mth.frac(fromX) : Mth.frac(fromX));
        double tY = tDeltaY * (stepY > 0 ? 1.0D - Mth.frac(fromY) : Mth.frac(fromY));
        double tZ = tDeltaZ * (stepZ > 0 ? 1.0D - Mth.frac(fromZ) : Mth.frac(fromZ));

        if (tX > 1.0D && tY > 1.0D && tZ > 1.0D) {
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            if (!lomka$walkBoxNoSet(fMinX, fMinY, fMinZ, fMaxX, fMaxY, fMaxZ, dx, dy, dz, cursor, visitor, 0)) {
                return false;
            }
            return lomka$walkBoxExcluding(tMinX, tMinY, tMinZ, tMaxX, tMaxY, tMaxZ,
                    fMinX, fMinY, fMinZ, fMaxX, fMaxY, fMaxZ, dx, dy, dz, cursor, visitor);
        }

        CursorState state = CURSOR_STATE.get();
        boolean borrowed = !state.inUse;
        BlockPos.MutableBlockPos cursor;
        LongOpenHashSet visited;
        if (borrowed) {
            state.inUse = true;
            cursor = state.cursor;
            visited = state.visited;
            visited.clear();
        } else {
            cursor = new BlockPos.MutableBlockPos();
            visited = new LongOpenHashSet(64);
        }

        try {
            if (!lomka$walkCorners(fMinX, fMinY, fMinZ, fMaxX, fMaxY, fMaxZ, dx, dy, dz, cursor, visited, false, visitor, 0)) {
                return false;
            }
            int cells = lomka$addCollisionsAlongTravel(visited, dx, dy, dz, boxX, boxY, boxZ, cornerX, cornerY, cornerZ,
                    fromX, fromY, fromZ, atX - fromX, atY - fromY, atZ - fromZ,
                    cellX, cellY, cellZ, stepX, stepY, stepZ, tDeltaX, tDeltaY, tDeltaZ, tX, tY, tZ,
                    cursor, visitor);
            if (cells < 0) {
                return false;
            }
            return lomka$walkCorners(tMinX, tMinY, tMinZ, tMaxX, tMaxY, tMaxZ, dx, dy, dz, cursor, visited, true, visitor, cells + 1);
        } finally {
            if (borrowed) {
                if (visited.size() > 256) {
                    visited.clear();
                    visited.trim(64);
                }
                state.inUse = false;
            }
        }
    }

    private static boolean lomka$visitIdle(AABB aabb, BlockStepVisitor visitor) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int minX = Mth.floor(aabb.minX), minY = Mth.floor(aabb.minY), minZ = Mth.floor(aabb.minZ);
        int maxX = Mth.floor(aabb.maxX), maxY = Mth.floor(aabb.maxY), maxZ = Mth.floor(aabb.maxZ);
        for (int z = minZ; z <= maxZ; z++) {
            for (int y = minY; y <= maxY; y++) {
                for (int x = minX; x <= maxX; x++) {
                    if (!visitor.visit(cursor.set(x, y, z), 0)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static int lomka$addCollisionsAlongTravel(
            LongOpenHashSet visited,
            double dx, double dy, double dz,
            double boxX, double boxY, double boxZ,
            int cornerX, int cornerY, int cornerZ,
            double fromX, double fromY, double fromZ,
            double dirX, double dirY, double dirZ,
            int cellX, int cellY, int cellZ,
            int stepX, int stepY, int stepZ,
            double tDeltaX, double tDeltaY, double tDeltaZ,
            double tX, double tY, double tZ,
            BlockPos.MutableBlockPos cursor,
            BlockStepVisitor visitor
    ) {
        int cells = 0;
        while (tX <= 1.0D || tY <= 1.0D || tZ <= 1.0D) {
            if (tX < tY) {
                if (tX < tZ) {
                    cellX += stepX; tX += tDeltaX;
                } else {
                    cellZ += stepZ; tZ += tDeltaZ;
                }
            } else if (tY < tZ) {
                cellY += stepY; tY += tDeltaY;
            } else {
                cellZ += stepZ; tZ += tDeltaZ;
            }

            // AABB#clip against the unit cell, inlined; a hit always yields t < 1.0, so 1.0 is the miss marker.
            double t = 1.0D;
            if (dirX > FACE_EPS) {
                double c = (cellX - fromX) / dirX;
                if (lomka$hit(c, t, fromY + c * dirY, cellY, cellY + 1) && lomka$hit(c, t, fromZ + c * dirZ, cellZ, cellZ + 1)) { t = c; }
            } else if (dirX < -FACE_EPS) {
                double c = (cellX + 1 - fromX) / dirX;
                if (lomka$hit(c, t, fromY + c * dirY, cellY, cellY + 1) && lomka$hit(c, t, fromZ + c * dirZ, cellZ, cellZ + 1)) { t = c; }
            }
            if (dirY > FACE_EPS) {
                double c = (cellY - fromY) / dirY;
                if (lomka$hit(c, t, fromZ + c * dirZ, cellZ, cellZ + 1) && lomka$hit(c, t, fromX + c * dirX, cellX, cellX + 1)) { t = c; }
            } else if (dirY < -FACE_EPS) {
                double c = (cellY + 1 - fromY) / dirY;
                if (lomka$hit(c, t, fromZ + c * dirZ, cellZ, cellZ + 1) && lomka$hit(c, t, fromX + c * dirX, cellX, cellX + 1)) { t = c; }
            }
            if (dirZ > FACE_EPS) {
                double c = (cellZ - fromZ) / dirZ;
                if (lomka$hit(c, t, fromX + c * dirX, cellX, cellX + 1) && lomka$hit(c, t, fromY + c * dirY, cellY, cellY + 1)) { t = c; }
            } else if (dirZ < -FACE_EPS) {
                double c = (cellZ + 1 - fromZ) / dirZ;
                if (lomka$hit(c, t, fromX + c * dirX, cellX, cellX + 1) && lomka$hit(c, t, fromY + c * dirY, cellY, cellY + 1)) { t = c; }
            }

            if (t < 1.0D) {
                ++cells;
                //? if >=26.4 {
                /*double hitX = Math.clamp(fromX + t * dirX, cellX + CELL_EPS, cellX + 1.0D - CELL_EPS);
                double hitY = Math.clamp(fromY + t * dirY, cellY + CELL_EPS, cellY + 1.0D - CELL_EPS);
                double hitZ = Math.clamp(fromZ + t * dirZ, cellZ + CELL_EPS, cellZ + 1.0D - CELL_EPS);*/
                //?} else {
                double hitX = Mth.clamp(fromX + t * dirX, cellX + CELL_EPS, cellX + 1.0D - CELL_EPS);
                double hitY = Mth.clamp(fromY + t * dirY, cellY + CELL_EPS, cellY + 1.0D - CELL_EPS);
                double hitZ = Mth.clamp(fromZ + t * dirZ, cellZ + CELL_EPS, cellZ + 1.0D - CELL_EPS);
                //?}
                int endX = Mth.floor(hitX - boxX * cornerX);
                int endY = Mth.floor(hitY - boxY * cornerY);
                int endZ = Mth.floor(hitZ - boxZ * cornerZ);
                if (!lomka$walkCorners(cellX, cellY, cellZ, endX, endY, endZ, dx, dy, dz, cursor, visited, true, visitor, cells)) {
                    return -1;
                }
            }
        }
        return cells;
    }

    private static boolean lomka$walkBoxNoSet(
            int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
            double dx, double dy, double dz, BlockPos.MutableBlockPos cursor, BlockStepVisitor visitor, int step) {
        return lomka$walkCorners(minX, minY, minZ, maxX, maxY, maxZ, dx, dy, dz, cursor, null, false, visitor, step);
    }

    private static boolean lomka$walkBoxExcluding(
            int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
            int exMinX, int exMinY, int exMinZ, int exMaxX, int exMaxY, int exMaxZ,
            double dx, double dy, double dz, BlockPos.MutableBlockPos cursor, BlockStepVisitor visitor) {
        int startY = dy >= 0.0D ? minY : maxY, dirY = dy >= 0.0D ? 1 : -1, countY = maxY - minY;
        int startX = dx >= 0.0D ? minX : maxX, dirX = dx >= 0.0D ? 1 : -1, countX = maxX - minX;
        int startZ = dz >= 0.0D ? minZ : maxZ, dirZ = dz >= 0.0D ? 1 : -1, countZ = maxZ - minZ;

        if (Math.abs(dx) < Math.abs(dz)) {
            for (int iy = 0; iy <= countY; iy++) {
                int y = startY + dirY * iy;
                boolean inY = y >= exMinY && y <= exMaxY;
                for (int iz = 0; iz <= countZ; iz++) {
                    int z = startZ + dirZ * iz;
                    boolean inYZ = inY && z >= exMinZ && z <= exMaxZ;
                    for (int ix = 0; ix <= countX; ix++) {
                        int x = startX + dirX * ix;
                        if ((!inYZ || x < exMinX || x > exMaxX) && !visitor.visit(cursor.set(x, y, z), 1)) {
                            return false;
                        }
                    }
                }
            }
        } else {
            for (int iy = 0; iy <= countY; iy++) {
                int y = startY + dirY * iy;
                boolean inY = y >= exMinY && y <= exMaxY;
                for (int ix = 0; ix <= countX; ix++) {
                    int x = startX + dirX * ix;
                    boolean inYX = inY && x >= exMinX && x <= exMaxX;
                    for (int iz = 0; iz <= countZ; iz++) {
                        int z = startZ + dirZ * iz;
                        if ((!inYX || z < exMinZ || z > exMaxZ) && !visitor.visit(cursor.set(x, y, z), 1)) {
                            return false;
                        }
                    }
                }
            }
        }
        return true;
    }

    /** Walks the box in vanilla's {@code BlockPos#betweenCornersInDirection} axis order ({@code Y} outer, {@code Z}/{@code X} selected by travel magnitude). */
    private static boolean lomka$walkCorners(
            int fromX, int fromY, int fromZ, int toX, int toY, int toZ,
            double dx, double dy, double dz,
            BlockPos.MutableBlockPos cursor, LongOpenHashSet visited, boolean skipVisited,
            BlockStepVisitor visitor, int step) {
        int minX = Math.min(fromX, toX), minY = Math.min(fromY, toY), minZ = Math.min(fromZ, toZ);
        int maxX = Math.max(fromX, toX), maxY = Math.max(fromY, toY), maxZ = Math.max(fromZ, toZ);
        int startY = dy >= 0.0D ? minY : maxY, dirY = dy >= 0.0D ? 1 : -1, countY = maxY - minY;
        int startX = dx >= 0.0D ? minX : maxX, dirX = dx >= 0.0D ? 1 : -1, countX = maxX - minX;
        int startZ = dz >= 0.0D ? minZ : maxZ, dirZ = dz >= 0.0D ? 1 : -1, countZ = maxZ - minZ;

        if (Math.abs(dx) < Math.abs(dz)) {
            for (int iy = 0; iy <= countY; iy++) {
                int y = startY + dirY * iy;
                for (int iz = 0; iz <= countZ; iz++) {
                    int z = startZ + dirZ * iz;
                    for (int ix = 0; ix <= countX; ix++) {
                        int x = startX + dirX * ix;
                        if (!lomka$visitCell(cursor, visitor, visited, x, y, z, step, skipVisited)) {
                            return false;
                        }
                    }
                }
            }
        } else {
            for (int iy = 0; iy <= countY; iy++) {
                int y = startY + dirY * iy;
                for (int ix = 0; ix <= countX; ix++) {
                    int x = startX + dirX * ix;
                    for (int iz = 0; iz <= countZ; iz++) {
                        int z = startZ + dirZ * iz;
                        if (!lomka$visitCell(cursor, visitor, visited, x, y, z, step, skipVisited)) {
                            return false;
                        }
                    }
                }
            }
        }
        return true;
    }

    private static boolean lomka$visitCell(
            BlockPos.MutableBlockPos cursor, BlockStepVisitor visitor, LongOpenHashSet visited,
            int x, int y, int z, int step, boolean skipVisited) {
        if (visited == null) {
            return visitor.visit(cursor.set(x, y, z), step);
        }
        if (skipVisited) {
            return !visited.add(BlockPos.asLong(x, y, z)) || visitor.visit(cursor.set(x, y, z), step);
        }
        if (!visitor.visit(cursor.set(x, y, z), step)) {
            return false;
        }
        visited.add(BlockPos.asLong(x, y, z));
        return true;
    }

    private static boolean lomka$hit(double t, double best, double along, int min, int max) {
        return 0.0D < t && t < best && min - FACE_EPS < along && along < max + FACE_EPS;
    }
}
//? }
