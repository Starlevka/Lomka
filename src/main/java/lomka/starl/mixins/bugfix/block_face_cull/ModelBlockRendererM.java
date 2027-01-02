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

package lomka.starl.mixins.bugfix.block_face_cull; // Works only w/o Sodium mod.

//? if >=26.1 {
/*import com.mojang.blaze3d.vertex.QuadInstance;
import java.util.List;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockModelLighter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ModelBlockRenderer.class)
public abstract class ModelBlockRendererM {

    @Shadow @Final private static Direction[] DIRECTIONS;
    @Shadow @Final private BlockModelLighter lighter;
    @Shadow @Final private BlockPos.MutableBlockPos scratchPos;
    @Shadow @Final private QuadInstance quadInstance;

    @Shadow
    private boolean shouldRenderFace(BlockAndTintGetter level, BlockState state, Direction direction, BlockPos pos) {
        throw new AssertionError();
    }

    @Shadow
    private void putQuadWithTint(BlockQuadOutput output, float x, float y, float z, BlockAndTintGetter level, BlockState state, BlockPos pos, BakedQuad quad) {
        throw new AssertionError();
    }

    // @author Starlev
    // @reason Fixes vanilla bitmask bug where (j & j1) == 1 and (k & j1) == 1 were checked instead of != 0.
    @Overwrite
    private void tesselateAmbientOcclusion(BlockQuadOutput output, float x, float y, float z, List<BlockStateModelPart> parts, BlockAndTintGetter level, BlockState state, BlockPos pos) {
        int j = 0;
        int k = 0;
        for (BlockStateModelPart part : parts) {
            for (Direction direction : DIRECTIONS) {
                int j1 = 1 << direction.ordinal();
                boolean flag1 = (j & j1) != 0;
                boolean flag2 = (k & j1) != 0;

                if (!flag1 || flag2) {
                    List<BakedQuad> quads = part.getQuads(direction);
                    if (!quads.isEmpty()) {
                        if (!flag1) {
                            flag2 = this.shouldRenderFace(level, state, direction, this.scratchPos.setWithOffset(pos, direction));
                            j |= j1;
                            if (flag2) {
                                k |= j1;
                            }
                        }

                        if (flag2) {
                            for (BakedQuad quad : quads) {
                                this.lighter.prepareQuadAmbientOcclusion(level, state, pos, quad, this.quadInstance);
                                this.putQuadWithTint(output, x, y, z, level, state, pos, quad);
                            }
                        }
                    }
                }
            }

            List<BakedQuad> unculled = part.getQuads(null);
            for (BakedQuad quad : unculled) {
                this.lighter.prepareQuadAmbientOcclusion(level, state, pos, quad, this.quadInstance);
                this.putQuadWithTint(output, x, y, z, level, state, pos, quad);
            }
        }
    }

    // @author Starlev
    // @reason Fixes the same bitmask bug for flat block rendering.
    @Overwrite
    private void tesselateFlat(BlockQuadOutput output, float x, float y, float z, List<BlockStateModelPart> parts, BlockAndTintGetter level, BlockState state, BlockPos pos) {
        int j = 0;
        int k = 0;
        for (BlockStateModelPart part : parts) {
            for (Direction direction : DIRECTIONS) {
                int j1 = 1 << direction.ordinal();
                boolean flag1 = (j & j1) != 0;
                boolean flag2 = (k & j1) != 0;

                if (!flag1 || flag2) {
                    List<BakedQuad> quads = part.getQuads(direction);
                    if (!quads.isEmpty()) {
                        BlockPos.MutableBlockPos mutablePos = this.scratchPos.setWithOffset(pos, direction);
                        if (!flag1) {
                            flag2 = this.shouldRenderFace(level, state, direction, mutablePos);
                            j |= j1;
                            if (flag2) {
                                k |= j1;
                            }
                        }

                        if (flag2) {
                            int light = this.lighter.getLightCoords(state, level, mutablePos);
                            for (BakedQuad quad : quads) {
                                this.lighter.prepareQuadFlat(level, state, pos, light, quad, this.quadInstance);
                                this.putQuadWithTint(output, x, y, z, level, state, pos, quad);
                            }
                        }
                    }
                }
            }

            List<BakedQuad> unculled = part.getQuads(null);
            for (BakedQuad quad : unculled) {
                this.lighter.prepareQuadFlat(level, state, pos, -1, quad, this.quadInstance);
                this.putQuadWithTint(output, x, y, z, level, state, pos, quad);
            }
        }
    }
}
*///?} else {
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ModelBlockRenderer.class)
public abstract class ModelBlockRendererM {

    @Shadow @Final private static Direction[] DIRECTIONS;

    @Shadow
    private static boolean shouldRenderFace(BlockAndTintGetter blockandtintgetter, BlockState blockstate, boolean flag, Direction direction, BlockPos blockpos) {
        throw new AssertionError();
    }

    @Shadow
    protected abstract void renderModelFaceAO(BlockAndTintGetter blockandtintgetter, BlockState blockstate, BlockPos blockpos, PoseStack posestack, VertexConsumer vertexconsumer, List<BakedQuad> list, ModelBlockRenderer.AmbientOcclusionRenderStorage modelblockrenderer_ambientocclusionrenderstorage, int i);

    @Shadow
    protected abstract void renderModelFaceFlat(BlockAndTintGetter blockandtintgetter, BlockState blockstate, BlockPos blockpos, int i, int j, boolean flag, PoseStack posestack, VertexConsumer vertexconsumer, List<BakedQuad> list, ModelBlockRenderer.CommonRenderStorage modelblockrenderer_commonrenderstorage);

    /**
     * @author Starlev
     * @reason Fixes vanilla bitmask bug where (j & j1) == 1 and (k & j1) == 1 were checked instead of != 0.
     */
    @Overwrite
    public void tesselateWithAO(BlockAndTintGetter blockandtintgetter, List<BlockModelPart> list, BlockState blockstate, BlockPos blockpos, PoseStack posestack, VertexConsumer vertexconsumer, boolean flag, int i) {
        ModelBlockRenderer.AmbientOcclusionRenderStorage storage = new ModelBlockRenderer.AmbientOcclusionRenderStorage();
        int j = 0;
        int k = 0;
        for (BlockModelPart blockmodelpart : list) {
            for (Direction direction : DIRECTIONS) {
                int j1 = 1 << direction.ordinal();
                boolean flag1 = (j & j1) != 0;
                boolean flag2 = (k & j1) != 0;

                if (!flag1 || flag2) {
                    List<BakedQuad> quads = blockmodelpart.getQuads(direction);
                    if (!quads.isEmpty()) {
                        if (!flag1) {
                            flag2 = shouldRenderFace(blockandtintgetter, blockstate, flag, direction, storage.scratchPos.setWithOffset(blockpos, direction));
                            j |= j1;
                            if (flag2) {
                                k |= j1;
                            }
                        }

                        if (flag2) {
                            this.renderModelFaceAO(blockandtintgetter, blockstate, blockpos, posestack, vertexconsumer, quads, storage, i);
                        }
                    }
                }
            }

            List<BakedQuad> unculled = blockmodelpart.getQuads(null);
            if (!unculled.isEmpty()) {
                this.renderModelFaceAO(blockandtintgetter, blockstate, blockpos, posestack, vertexconsumer, unculled, storage, i);
            }
        }
    }

    /**
     * @author Starlev
     * @reason Fixes the same bitmask bug for flat block rendering.
     */
    @Overwrite
    public void tesselateWithoutAO(BlockAndTintGetter blockandtintgetter, List<BlockModelPart> list, BlockState blockstate, BlockPos blockpos, PoseStack posestack, VertexConsumer vertexconsumer, boolean flag, int i) {
        ModelBlockRenderer.CommonRenderStorage storage = new ModelBlockRenderer.CommonRenderStorage();
        int j = 0;
        int k = 0;
        for (BlockModelPart blockmodelpart : list) {
            for (Direction direction : DIRECTIONS) {
                int j1 = 1 << direction.ordinal();
                boolean flag1 = (j & j1) != 0;
                boolean flag2 = (k & j1) != 0;

                if (!flag1 || flag2) {
                    List<BakedQuad> quads = blockmodelpart.getQuads(direction);
                    if (!quads.isEmpty()) {
                        BlockPos.MutableBlockPos mutablePos = storage.scratchPos.setWithOffset(blockpos, direction);
                        if (!flag1) {
                            flag2 = shouldRenderFace(blockandtintgetter, blockstate, flag, direction, mutablePos);
                            j |= j1;
                            if (flag2) {
                                k |= j1;
                            }
                        }

                        if (flag2) {
                            int light = storage.cache.getLightColor(blockstate, blockandtintgetter, mutablePos);
                            this.renderModelFaceFlat(blockandtintgetter, blockstate, blockpos, light, i, false, posestack, vertexconsumer, quads, storage);
                        }
                    }
                }
            }

            List<BakedQuad> unculled = blockmodelpart.getQuads(null);
            if (!unculled.isEmpty()) {
                this.renderModelFaceFlat(blockandtintgetter, blockstate, blockpos, -1, i, true, posestack, vertexconsumer, unculled, storage);
            }
        }
    }
}
//?}
