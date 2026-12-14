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

package lomka.starl.mixins.render.lighting.block_model;

import com.mojang.blaze3d.vertex.QuadInstance;
import lomka.starl.common.render.lighting.BlockLightCache;
import lomka.starl.common.render.lighting.IBlockLightCache;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockModelLighter;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Evaluates smooth block ambient occlusion over a 20x20x20 generation-stamped section grid. */
@Mixin(BlockModelLighter.class)
public abstract class BlockModelLighterM {

    @Unique
    private static final Direction[] LOMKA_DIRS = {
        Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    @Unique private static final int[] LOMKA_DX = {0, 0, 0, 0, -1, 1};
    @Unique private static final int[] LOMKA_DY = {-1, 1, 0, 0, 0, 0};
    @Unique private static final int[] LOMKA_DZ = {0, 0, -1, 1, 0, 0};

    @Unique
    private static final int[] LOMKA_STRIDE = {
        -BlockLightCache.STRIDE_Y,
        BlockLightCache.STRIDE_Y,
        -BlockLightCache.STRIDE_Z,
        BlockLightCache.STRIDE_Z,
        -BlockLightCache.STRIDE_X,
        BlockLightCache.STRIDE_X
    };

    // Corner directions matching BlockModelLighter.AdjacencyInfo.corners[0..3]
    @Unique
    private static final int[][] LOMKA_CORNER_DIRS = {
        {4, 5, 2, 3},
        {5, 4, 2, 3},
        {1, 0, 5, 4},
        {4, 5, 0, 1},
        {1, 0, 2, 3},
        {0, 1, 2, 3}
    };

    // Vertex remapping matching BlockModelLighter.AmbientVertexRemap
    @Unique
    private static final int[][] LOMKA_VERT_REMAP = {
        {0, 1, 2, 3},
        {2, 3, 0, 1},
        {3, 0, 1, 2},
        {0, 1, 2, 3},
        {3, 0, 1, 2},
        {1, 2, 3, 0}
    };

    // Weight indices [face][vertex][0..7] matching BlockModelLighter.AdjacencyInfo
    @Unique
    private static final byte[][][] LOMKA_WEIGHT_INDICES = {
        {{10, 3, 10, 9, 4, 9, 4, 3}, {10, 2, 10, 8, 4, 8, 4, 2}, {11, 2, 11, 8, 5, 8, 5, 2}, {11, 3, 11, 9, 5, 9, 5, 3}},
        {{5, 3, 5, 9, 11, 9, 11, 3}, {5, 2, 5, 8, 11, 8, 11, 2}, {4, 2, 4, 8, 10, 8, 10, 2}, {4, 3, 4, 9, 10, 9, 10, 3}},
        {{1, 10, 1, 4, 7, 4, 7, 10}, {1, 11, 1, 5, 7, 5, 7, 11}, {0, 11, 0, 5, 6, 5, 6, 11}, {0, 10, 0, 4, 6, 4, 6, 10}},
        {{1, 10, 7, 10, 7, 4, 1, 4}, {0, 10, 6, 10, 6, 4, 0, 4}, {0, 11, 6, 11, 6, 5, 0, 5}, {1, 11, 7, 11, 7, 5, 1, 5}},
        {{1, 3, 1, 9, 7, 9, 7, 3}, {1, 2, 1, 8, 7, 8, 7, 2}, {0, 2, 0, 8, 6, 8, 6, 2}, {0, 3, 0, 9, 6, 9, 6, 3}},
        {{6, 3, 6, 9, 0, 9, 0, 3}, {6, 2, 6, 8, 0, 8, 0, 2}, {7, 2, 7, 8, 1, 8, 1, 2}, {7, 3, 7, 9, 1, 9, 1, 3}}
    };

    @Shadow @Final private BlockModelLighter.Cache cache;
    @Shadow @Final private BlockPos.MutableBlockPos scratchPos;
    @Shadow private boolean faceCubic;
    @Shadow private boolean facePartial;
    @Shadow @Final private float[] faceShape;

    @Unique private BlockPos.MutableBlockPos lomka$basePos;

    //? if >=26.3 {
    /*@Shadow
    private static float getDirectionalBrightness(CardinalLighting cardinalLighting, BakedQuad quad, Direction actualDirection) {
        throw new AssertionError();
    }*/
    //?}

    @Unique
    private BlockPos.MutableBlockPos lomka$basePos() {
        BlockPos.MutableBlockPos pos = this.lomka$basePos;
        if (pos == null) {
            pos = new BlockPos.MutableBlockPos();
            this.lomka$basePos = pos;
        }
        return pos;
    }

    @Unique
    private void lomka$prepareQuadBounds(BlockAndTintGetter level, BlockState state, BlockPos pos, BakedQuad quad) {
        Vector3fc p0 = quad.position(0);
        Vector3fc p1 = quad.position(1);
        Vector3fc p2 = quad.position(2);
        Vector3fc p3 = quad.position(3);

        float minX = Math.min(Math.min(p0.x(), p1.x()), Math.min(p2.x(), p3.x()));
        float minY = Math.min(Math.min(p0.y(), p1.y()), Math.min(p2.y(), p3.y()));
        float minZ = Math.min(Math.min(p0.z(), p1.z()), Math.min(p2.z(), p3.z()));
        float maxX = Math.max(Math.max(p0.x(), p1.x()), Math.max(p2.x(), p3.x()));
        float maxY = Math.max(Math.max(p0.y(), p1.y()), Math.max(p2.y(), p3.y()));
        float maxZ = Math.max(Math.max(p0.z(), p1.z()), Math.max(p2.z(), p3.z()));

        Direction dir = quad.direction();
        boolean partial = switch (dir) {
            case DOWN, UP -> minX >= 1.0E-4F || minZ >= 1.0E-4F || maxX <= 0.9999F || maxZ <= 0.9999F;
            case NORTH, SOUTH -> minX >= 1.0E-4F || minY >= 1.0E-4F || maxX <= 0.9999F || maxY <= 0.9999F;
            case WEST, EAST -> minY >= 1.0E-4F || minZ >= 1.0E-4F || maxY <= 0.9999F || maxZ <= 0.9999F;
        };
        this.facePartial = partial;

        if (partial) {
            float[] shape = this.faceShape;
            shape[0] = minY;
            shape[1] = maxY;
            shape[2] = minZ;
            shape[3] = maxZ;
            shape[4] = minX;
            shape[5] = maxX;
            shape[6] = 1.0F - minY;
            shape[7] = 1.0F - maxY;
            shape[8] = 1.0F - minZ;
            shape[9] = 1.0F - maxZ;
            shape[10] = 1.0F - minX;
            shape[11] = 1.0F - maxX;
        }

        this.faceCubic = switch (dir) {
            case DOWN -> minY == maxY && (minY < 1.0E-4F || state.isCollisionShapeFullBlock(level, pos));
            case UP -> minY == maxY && (maxY > 0.9999F || state.isCollisionShapeFullBlock(level, pos));
            case NORTH -> minZ == maxZ && (minZ < 1.0E-4F || state.isCollisionShapeFullBlock(level, pos));
            case SOUTH -> minZ == maxZ && (maxZ > 0.9999F || state.isCollisionShapeFullBlock(level, pos));
            case WEST -> minX == maxX && (minX < 1.0E-4F || state.isCollisionShapeFullBlock(level, pos));
            case EAST -> minX == maxX && (maxX > 0.9999F || state.isCollisionShapeFullBlock(level, pos));
        };
    }

    /**
     * @author Starlev
     * @reason Evaluates smooth ambient occlusion directly on a flat 20x20x20 section cache without per-quad BlockPos allocations or linked-map thrashing.
     */
    @Overwrite
    public void prepareQuadAmbientOcclusion(
        BlockAndTintGetter level,
        BlockState state,
        BlockPos centerPosition,
        BakedQuad quad,
        QuadInstance outputInstance
    ) {
        this.lomka$prepareQuadBounds(level, state, centerPosition, quad);
        Direction direction = quad.direction();
        int fIdx = direction.get3DDataValue();
        int cx = centerPosition.getX();
        int cy = centerPosition.getY();
        int cz = centerPosition.getZ();

        BlockLightCache flatCache = ((IBlockLightCache) this.cache).lomka$flatCache();
        int centerGridIdx = flatCache.tryGetCenterIndex(level, cx, cy, cz);

        int light0, light1, light2, light3;
        float shade0, shade1, shade2, shade3;
        int lightCorner02, lightCorner03, lightCorner12, lightCorner13;
        float shadeCorner02, shadeCorner03, shadeCorner12, shadeCorner13;
        int lightCenter;
        float shadeCenter;

        if (centerGridIdx >= 0) {
            flatCache.seedCenterState(centerGridIdx, state);
            int fDx = LOMKA_DX[fIdx];
            int fDy = LOMKA_DY[fIdx];
            int fDz = LOMKA_DZ[fIdx];
            int fStride = LOMKA_STRIDE[fIdx];

            boolean cubic = this.faceCubic;
            int baseIdx = cubic ? centerGridIdx + fStride : centerGridIdx;
            int bx = cubic ? cx + fDx : cx;
            int by = cubic ? cy + fDy : cy;
            int bz = cubic ? cz + fDz : cz;

            int[] cDirs = LOMKA_CORNER_DIRS[fIdx];
            int d0 = cDirs[0], d1 = cDirs[1], d2 = cDirs[2], d3 = cDirs[3];
            int s0 = LOMKA_STRIDE[d0], s1 = LOMKA_STRIDE[d1], s2 = LOMKA_STRIDE[d2], s3 = LOMKA_STRIDE[d3];

            int dx0 = LOMKA_DX[d0], dy0 = LOMKA_DY[d0], dz0 = LOMKA_DZ[d0];
            int dx1 = LOMKA_DX[d1], dy1 = LOMKA_DY[d1], dz1 = LOMKA_DZ[d1];
            int dx2 = LOMKA_DX[d2], dy2 = LOMKA_DY[d2], dz2 = LOMKA_DZ[d2];
            int dx3 = LOMKA_DX[d3], dy3 = LOMKA_DY[d3], dz3 = LOMKA_DZ[d3];

            int idx0 = baseIdx + s0;
            light0 = flatCache.getLightCoordsByIndex(level, idx0, bx + dx0, by + dy0, bz + dz0);
            shade0 = flatCache.getShadeByIndex(level, idx0, bx + dx0, by + dy0, bz + dz0);

            int idx1 = baseIdx + s1;
            light1 = flatCache.getLightCoordsByIndex(level, idx1, bx + dx1, by + dy1, bz + dz1);
            shade1 = flatCache.getShadeByIndex(level, idx1, bx + dx1, by + dy1, bz + dz1);

            int idx2 = baseIdx + s2;
            light2 = flatCache.getLightCoordsByIndex(level, idx2, bx + dx2, by + dy2, bz + dz2);
            shade2 = flatCache.getShadeByIndex(level, idx2, bx + dx2, by + dy2, bz + dz2);

            int idx3 = baseIdx + s3;
            light3 = flatCache.getLightCoordsByIndex(level, idx3, bx + dx3, by + dy3, bz + dz3);
            shade3 = flatCache.getShadeByIndex(level, idx3, bx + dx3, by + dy3, bz + dz3);

            boolean perm0 = flatCache.isPermeableByIndex(level, idx0 + fStride, bx + dx0 + fDx, by + dy0 + fDy, bz + dz0 + fDz);
            boolean perm1 = flatCache.isPermeableByIndex(level, idx1 + fStride, bx + dx1 + fDx, by + dy1 + fDy, bz + dz1 + fDz);
            boolean perm2 = flatCache.isPermeableByIndex(level, idx2 + fStride, bx + dx2 + fDx, by + dy2 + fDy, bz + dz2 + fDz);
            boolean perm3 = flatCache.isPermeableByIndex(level, idx3 + fStride, bx + dx3 + fDx, by + dy3 + fDy, bz + dz3 + fDz);

            if (!perm2 && !perm0) {
                shadeCorner02 = shade0;
                lightCorner02 = light0;
            } else {
                int idx02 = idx0 + s2;
                int x02 = bx + dx0 + dx2, y02 = by + dy0 + dy2, z02 = bz + dz0 + dz2;
                shadeCorner02 = flatCache.getShadeByIndex(level, idx02, x02, y02, z02);
                lightCorner02 = flatCache.getLightCoordsByIndex(level, idx02, x02, y02, z02);
            }

            if (!perm3 && !perm0) {
                shadeCorner03 = shade0;
                lightCorner03 = light0;
            } else {
                int idx03 = idx0 + s3;
                int x03 = bx + dx0 + dx3, y03 = by + dy0 + dy3, z03 = bz + dz0 + dz3;
                shadeCorner03 = flatCache.getShadeByIndex(level, idx03, x03, y03, z03);
                lightCorner03 = flatCache.getLightCoordsByIndex(level, idx03, x03, y03, z03);
            }

            if (!perm2 && !perm1) {
                shadeCorner12 = shade0;
                lightCorner12 = light0;
            } else {
                int idx12 = idx1 + s2;
                int x12 = bx + dx1 + dx2, y12 = by + dy1 + dy2, z12 = bz + dz1 + dz2;
                shadeCorner12 = flatCache.getShadeByIndex(level, idx12, x12, y12, z12);
                lightCorner12 = flatCache.getLightCoordsByIndex(level, idx12, x12, y12, z12);
            }

            if (!perm3 && !perm1) {
                shadeCorner13 = shade0;
                lightCorner13 = light0;
            } else {
                int idx13 = idx1 + s3;
                int x13 = bx + dx1 + dx3, y13 = by + dy1 + dy3, z13 = bz + dz1 + dz3;
                shadeCorner13 = flatCache.getShadeByIndex(level, idx13, x13, y13, z13);
                lightCorner13 = flatCache.getLightCoordsByIndex(level, idx13, x13, y13, z13);
            }

            int nextIdx = centerGridIdx + fStride;
            int nx = cx + fDx, ny = cy + fDy, nz = cz + fDz;
            if (cubic || !flatCache.isSolidRenderByIndex(level, nextIdx, nx, ny, nz)) {
                lightCenter = flatCache.getLightCoordsByIndex(level, nextIdx, nx, ny, nz);
            } else {
                lightCenter = flatCache.getLightCoordsByIndex(level, centerGridIdx, cx, cy, cz);
            }

            shadeCenter = flatCache.getShadeByIndex(level, baseIdx, bx, by, bz);
        } else {
            BlockPos basePos = this.faceCubic ? this.lomka$basePos().setWithOffset(centerPosition, direction) : centerPosition;
            int[] cDirs = LOMKA_CORNER_DIRS[fIdx];
            Direction c0 = LOMKA_DIRS[cDirs[0]];
            Direction c1 = LOMKA_DIRS[cDirs[1]];
            Direction c2 = LOMKA_DIRS[cDirs[2]];
            Direction c3 = LOMKA_DIRS[cDirs[3]];
            BlockPos.MutableBlockPos pos = this.scratchPos;

            pos.setWithOffset(basePos, c0);
            BlockState st0 = level.getBlockState(pos);
            light0 = this.cache.getLightCoords(st0, level, pos);
            shade0 = this.cache.getShadeBrightness(st0, level, pos);

            pos.setWithOffset(basePos, c1);
            BlockState st1 = level.getBlockState(pos);
            light1 = this.cache.getLightCoords(st1, level, pos);
            shade1 = this.cache.getShadeBrightness(st1, level, pos);

            pos.setWithOffset(basePos, c2);
            BlockState st2 = level.getBlockState(pos);
            light2 = this.cache.getLightCoords(st2, level, pos);
            shade2 = this.cache.getShadeBrightness(st2, level, pos);

            pos.setWithOffset(basePos, c3);
            BlockState st3 = level.getBlockState(pos);
            light3 = this.cache.getLightCoords(st3, level, pos);
            shade3 = this.cache.getShadeBrightness(st3, level, pos);

            //? if >=26.3 {
            /*boolean perm0 = level.getBlockState(pos.setWithOffset(basePos, c0).move(direction)).isLightPermeable();
            boolean perm1 = level.getBlockState(pos.setWithOffset(basePos, c1).move(direction)).isLightPermeable();
            boolean perm2 = level.getBlockState(pos.setWithOffset(basePos, c2).move(direction)).isLightPermeable();
            boolean perm3 = level.getBlockState(pos.setWithOffset(basePos, c3).move(direction)).isLightPermeable();*/
            //?} else {
            BlockState corner0 = level.getBlockState(pos.setWithOffset(basePos, c0).move(direction));
            boolean perm0 = !corner0.isViewBlocking(level, pos) || corner0.getLightDampening() == 0;
            BlockState corner1 = level.getBlockState(pos.setWithOffset(basePos, c1).move(direction));
            boolean perm1 = !corner1.isViewBlocking(level, pos) || corner1.getLightDampening() == 0;
            BlockState corner2 = level.getBlockState(pos.setWithOffset(basePos, c2).move(direction));
            boolean perm2 = !corner2.isViewBlocking(level, pos) || corner2.getLightDampening() == 0;
            BlockState corner3 = level.getBlockState(pos.setWithOffset(basePos, c3).move(direction));
            boolean perm3 = !corner3.isViewBlocking(level, pos) || corner3.getLightDampening() == 0;
            //?}

            if (!perm2 && !perm0) {
                shadeCorner02 = shade0;
                lightCorner02 = light0;
            } else {
                pos.setWithOffset(basePos, c0).move(c2);
                BlockState st02 = level.getBlockState(pos);
                shadeCorner02 = this.cache.getShadeBrightness(st02, level, pos);
                lightCorner02 = this.cache.getLightCoords(st02, level, pos);
            }

            if (!perm3 && !perm0) {
                shadeCorner03 = shade0;
                lightCorner03 = light0;
            } else {
                pos.setWithOffset(basePos, c0).move(c3);
                BlockState st03 = level.getBlockState(pos);
                shadeCorner03 = this.cache.getShadeBrightness(st03, level, pos);
                lightCorner03 = this.cache.getLightCoords(st03, level, pos);
            }

            if (!perm2 && !perm1) {
                shadeCorner12 = shade0;
                lightCorner12 = light0;
            } else {
                pos.setWithOffset(basePos, c1).move(c2);
                BlockState st12 = level.getBlockState(pos);
                shadeCorner12 = this.cache.getShadeBrightness(st12, level, pos);
                lightCorner12 = this.cache.getLightCoords(st12, level, pos);
            }

            if (!perm3 && !perm1) {
                shadeCorner13 = shade0;
                lightCorner13 = light0;
            } else {
                pos.setWithOffset(basePos, c1).move(c3);
                BlockState st13 = level.getBlockState(pos);
                shadeCorner13 = this.cache.getShadeBrightness(st13, level, pos);
                lightCorner13 = this.cache.getLightCoords(st13, level, pos);
            }

            pos.setWithOffset(centerPosition, direction);
            BlockState nextState = level.getBlockState(pos);
            if (this.faceCubic || !nextState.isSolidRender()) {
                lightCenter = this.cache.getLightCoords(nextState, level, pos);
            } else {
                lightCenter = this.cache.getLightCoords(state, level, centerPosition);
            }

            shadeCenter = this.faceCubic
                ? this.cache.getShadeBrightness(nextState, level, pos)
                : this.cache.getShadeBrightness(state, level, centerPosition);
        }

        int[] remap = LOMKA_VERT_REMAP[fIdx];
        int v0 = remap[0], v1 = remap[1], v2 = remap[2], v3 = remap[3];

        float shadeV0 = (shade3 + shade0 + shadeCorner03 + shadeCenter) * 0.25F;
        float shadeV1 = (shade2 + shade0 + shadeCorner02 + shadeCenter) * 0.25F;
        float shadeV2 = (shade2 + shade1 + shadeCorner12 + shadeCenter) * 0.25F;
        float shadeV3 = (shade3 + shade1 + shadeCorner13 + shadeCenter) * 0.25F;

        int tc0 = LightCoordsUtil.smoothBlend(light3, light0, lightCorner03, lightCenter);
        int tc1 = LightCoordsUtil.smoothBlend(light2, light0, lightCorner02, lightCenter);
        int tc2 = LightCoordsUtil.smoothBlend(light2, light1, lightCorner12, lightCenter);
        int tc3 = LightCoordsUtil.smoothBlend(light3, light1, lightCorner13, lightCenter);

        if (this.facePartial) {
            float[] shape = this.faceShape;
            byte[][] wTable = LOMKA_WEIGHT_INDICES[fIdx];

            byte[] w0 = wTable[0];
            float v0w01 = shape[w0[0]] * shape[w0[1]];
            float v0w23 = shape[w0[2]] * shape[w0[3]];
            float v0w45 = shape[w0[4]] * shape[w0[5]];
            float v0w67 = shape[w0[6]] * shape[w0[7]];

            byte[] w1 = wTable[1];
            float v1w01 = shape[w1[0]] * shape[w1[1]];
            float v1w23 = shape[w1[2]] * shape[w1[3]];
            float v1w45 = shape[w1[4]] * shape[w1[5]];
            float v1w67 = shape[w1[6]] * shape[w1[7]];

            byte[] w2 = wTable[2];
            float v2w01 = shape[w2[0]] * shape[w2[1]];
            float v2w23 = shape[w2[2]] * shape[w2[3]];
            float v2w45 = shape[w2[4]] * shape[w2[5]];
            float v2w67 = shape[w2[6]] * shape[w2[7]];

            byte[] w3 = wTable[3];
            float v3w01 = shape[w3[0]] * shape[w3[1]];
            float v3w23 = shape[w3[2]] * shape[w3[3]];
            float v3w45 = shape[w3[4]] * shape[w3[5]];
            float v3w67 = shape[w3[6]] * shape[w3[7]];

            //? if >=26.4 {
            /*outputInstance.setBrightness(v0, (short) ARGB.as8BitChannel(Math.clamp(shadeV0 * v0w01 + shadeV1 * v0w23 + shadeV2 * v0w45 + shadeV3 * v0w67, 0.0F, 1.0F)));
            outputInstance.setBrightness(v1, (short) ARGB.as8BitChannel(Math.clamp(shadeV0 * v1w01 + shadeV1 * v1w23 + shadeV2 * v1w45 + shadeV3 * v1w67, 0.0F, 1.0F)));
            outputInstance.setBrightness(v2, (short) ARGB.as8BitChannel(Math.clamp(shadeV0 * v2w01 + shadeV1 * v2w23 + shadeV2 * v2w45 + shadeV3 * v2w67, 0.0F, 1.0F)));
            outputInstance.setBrightness(v3, (short) ARGB.as8BitChannel(Math.clamp(shadeV0 * v3w01 + shadeV1 * v3w23 + shadeV2 * v3w45 + shadeV3 * v3w67, 0.0F, 1.0F)));*/
            //?} else {
            outputInstance.setColor(v0, ARGB.gray(Math.clamp(shadeV0 * v0w01 + shadeV1 * v0w23 + shadeV2 * v0w45 + shadeV3 * v0w67, 0.0F, 1.0F)));
            outputInstance.setColor(v1, ARGB.gray(Math.clamp(shadeV0 * v1w01 + shadeV1 * v1w23 + shadeV2 * v1w45 + shadeV3 * v1w67, 0.0F, 1.0F)));
            outputInstance.setColor(v2, ARGB.gray(Math.clamp(shadeV0 * v2w01 + shadeV1 * v2w23 + shadeV2 * v2w45 + shadeV3 * v2w67, 0.0F, 1.0F)));
            outputInstance.setColor(v3, ARGB.gray(Math.clamp(shadeV0 * v3w01 + shadeV1 * v3w23 + shadeV2 * v3w45 + shadeV3 * v3w67, 0.0F, 1.0F)));
            //?}

            outputInstance.setLightCoords(v0, LightCoordsUtil.smoothWeightedBlend(tc0, tc1, tc2, tc3, v0w01, v0w23, v0w45, v0w67));
            outputInstance.setLightCoords(v1, LightCoordsUtil.smoothWeightedBlend(tc0, tc1, tc2, tc3, v1w01, v1w23, v1w45, v1w67));
            outputInstance.setLightCoords(v2, LightCoordsUtil.smoothWeightedBlend(tc0, tc1, tc2, tc3, v2w01, v2w23, v2w45, v2w67));
            outputInstance.setLightCoords(v3, LightCoordsUtil.smoothWeightedBlend(tc0, tc1, tc2, tc3, v3w01, v3w23, v3w45, v3w67));
        } else {
            outputInstance.setLightCoords(v0, tc0);
            outputInstance.setLightCoords(v1, tc1);
            outputInstance.setLightCoords(v2, tc2);
            outputInstance.setLightCoords(v3, tc3);

            //? if >=26.4 {
            /*outputInstance.setBrightness(v0, (short) ARGB.as8BitChannel(shadeV0));
            outputInstance.setBrightness(v1, (short) ARGB.as8BitChannel(shadeV1));
            outputInstance.setBrightness(v2, (short) ARGB.as8BitChannel(shadeV2));
            outputInstance.setBrightness(v3, (short) ARGB.as8BitChannel(shadeV3));*/
            //?} else {
            outputInstance.setColor(v0, ARGB.gray(shadeV0));
            outputInstance.setColor(v1, ARGB.gray(shadeV1));
            outputInstance.setColor(v2, ARGB.gray(shadeV2));
            outputInstance.setColor(v3, ARGB.gray(shadeV3));
            //?}
        }

        //? if >=26.4 {
        /*outputInstance.scaleBrightness(getDirectionalBrightness(level.cardinalLighting(), quad, direction));*/
        //?} else if >=26.3 {
        /*outputInstance.scaleColor(getDirectionalBrightness(level.cardinalLighting(), quad, direction));*/
        //?} else {
        CardinalLighting cardinalLighting = level.cardinalLighting();
        outputInstance.scaleColor(quad.materialInfo().shade() ? cardinalLighting.byFace(direction) : cardinalLighting.up());
        //?}
    }
}
