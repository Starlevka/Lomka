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

package lomka.starl.common.world.collisions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Cursor3D;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Shared block-collision scanning and shape-intersection helpers. */
public final class BlockCollisionsCheck {

    /** Callback bridge implemented by {@code BlockCollisionsM} to reuse its cached chunk and entity shape fields. */
    public interface CollisionSource {
        BlockGetter lomka$getChunk(int blockX, int blockZ);

        VoxelShape lomka$getOrCreateEntityShape();
    }

    private BlockCollisionsCheck() {}

    /** Advances {@code cursor} to the next intersecting block collision shape, or {@code null} when exhausted. */
    public static VoxelShape nextCollisionShape(
            CollisionSource source,
            Cursor3D cursor,
            BlockPos.MutableBlockPos pos,
            AABB box,
            CollisionContext context,
            CollisionGetter getter,
            boolean onlySuffocatingBlocks
    ) {
        while (cursor.advance()) {
            int i = cursor.nextX();
            int j = cursor.nextY();
            int k = cursor.nextZ();
            int type = cursor.getNextType();
            if (type == 3) {
                continue;
            }

            BlockGetter blockgetter = source.lomka$getChunk(i, k);
            if (blockgetter == null) {
                continue;
            }

            pos.set(i, j, k);
            BlockState blockstate = blockgetter.getBlockState(pos);
            if ((onlySuffocatingBlocks && !blockstate.isSuffocating(blockgetter, pos))
                    || (type == 1 && !blockstate.hasLargeCollisionShape())
                    || (type == 2 && !blockstate.is(Blocks.MOVING_PISTON))) {
                continue;
            }

            VoxelShape shape = getCollisionShape(blockstate, context, getter, pos);
            if (shape == Shapes.block()) {
                if (box.intersects((double) i, (double) j, (double) k, (double) i + 1.0D, (double) j + 1.0D, (double) k + 1.0D)) {
                    return shape.move((double) i, (double) j, (double) k);
                }
                continue;
            }

            if (shape.isEmpty() || outsideBounds(shape, i, j, k, box)) {
                continue;
            }

            VoxelShape moved = intersectMoved(shape, i, j, k, source.lomka$getOrCreateEntityShape());
            if (moved != null) {
                return moved;
            }
        }
        return null;
    }

    private static VoxelShape getCollisionShape(BlockState state, CollisionContext context, CollisionGetter getter, BlockPos pos) {
        //? if >=1.21.4 {
        return context.getCollisionShape(state, getter, pos);
        //?} else {
        /*return state.getCollisionShape(getter, pos, context);
        *///?}
    }

    private static boolean outsideBounds(VoxelShape shape, int x, int y, int z, AABB box) {
        return (double) x + shape.max(Direction.Axis.X) < box.minX - 2.0E-7D
                || (double) x + shape.min(Direction.Axis.X) > box.maxX + 2.0E-7D
                || (double) y + shape.max(Direction.Axis.Y) < box.minY - 2.0E-7D
                || (double) y + shape.min(Direction.Axis.Y) > box.maxY + 2.0E-7D
                || (double) z + shape.max(Direction.Axis.Z) < box.minZ - 2.0E-7D
                || (double) z + shape.min(Direction.Axis.Z) > box.maxZ + 2.0E-7D;
    }

    private static VoxelShape intersectMoved(VoxelShape shape, int x, int y, int z, VoxelShape entityShape) {
        if (entityShape.isEmpty()) {
            return null;
        }
        VoxelShape moved = shape.move((double) x, (double) y, (double) z);
        if (moved.isEmpty() || !Shapes.joinIsNotEmpty(moved, entityShape, BooleanOp.AND)) {
            return null;
        }
        return moved;
    }

    //? if >=1.21.9 {
    /** Direct boolean block-collision probe backing {@link CollisionGetter#noBlockCollision}. */
    public static boolean noBlockCollision(CollisionGetter getter, Entity entity, AABB aabb, boolean liquid) {
        final CollisionContext context = entity == null
                ? (liquid ? CollisionContext.emptyWithFluidCollisions() : CollisionContext.empty())
                : CollisionContext.of(entity, liquid);

        int minX = Mth.floor(aabb.minX - 1.0E-7D) - 1;
        int maxX = Mth.floor(aabb.maxX + 1.0E-7D) + 1;
        int minY = Mth.floor(aabb.minY - 1.0E-7D) - 1;
        int maxY = Mth.floor(aabb.maxY + 1.0E-7D) + 1;
        int minZ = Mth.floor(aabb.minZ - 1.0E-7D) - 1;
        int maxZ = Mth.floor(aabb.maxZ + 1.0E-7D) + 1;

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockGetter cachedChunk = null;
        int cachedChunkX = Integer.MIN_VALUE;
        int cachedChunkZ = Integer.MIN_VALUE;
        VoxelShape entityShape = null;

        for (int k = minZ; k <= maxZ; k++) {
            int tz = (k == minZ || k == maxZ) ? 1 : 0;
            for (int j = minY; j <= maxY; j++) {
                int tyz = tz + ((j == minY || j == maxY) ? 1 : 0);
                int xStart = tyz == 2 ? minX + 1 : minX;
                int xEnd = tyz == 2 ? maxX - 1 : maxX;
                for (int i = xStart; i <= xEnd; i++) {
                    int type = tyz + ((i == minX || i == maxX) ? 1 : 0);

                    int cx = SectionPos.blockToSectionCoord(i);
                    int cz = SectionPos.blockToSectionCoord(k);
                    BlockGetter chunk;
                    if (cachedChunk != null && cx == cachedChunkX && cz == cachedChunkZ) {
                        chunk = cachedChunk;
                    } else {
                        chunk = getter.getChunkForCollisions(cx, cz);
                        cachedChunk = chunk;
                        cachedChunkX = cx;
                        cachedChunkZ = cz;
                    }
                    if (chunk == null) {
                        continue;
                    }

                    pos.set(i, j, k);
                    BlockState state = chunk.getBlockState(pos);
                    if ((type == 1 && !state.hasLargeCollisionShape()) || (type == 2 && !state.is(Blocks.MOVING_PISTON))) {
                        continue;
                    }

                    VoxelShape shape = getCollisionShape(state, context, getter, pos);
                    if (shape == Shapes.block()) {
                        if (aabb.intersects((double) i, (double) j, (double) k, (double) i + 1.0D, (double) j + 1.0D, (double) k + 1.0D)) {
                            return false;
                        }
                        continue;
                    }
                    if (shape.isEmpty() || outsideBounds(shape, i, j, k, aabb)) {
                        continue;
                    }

                    if (entityShape == null) {
                        entityShape = Shapes.create(aabb);
                    }
                    if (intersectMoved(shape, i, j, k, entityShape) != null) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
    //?}
}
