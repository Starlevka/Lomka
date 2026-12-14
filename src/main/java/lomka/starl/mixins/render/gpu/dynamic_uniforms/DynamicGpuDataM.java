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

package lomka.starl.mixins.render.gpu.dynamic_uniforms;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import lomka.starl.common.render.gpu.IDynamicGpuData;
import net.minecraft.client.renderer.DynamicGpuData;
import net.minecraft.client.renderer.DynamicGpuDataStorageMapped;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** 26.3 successor of {@link DynamicUniformsM}: compares and writes transform uniforms directly via {@link IDynamicGpuData}. */
@Mixin(DynamicGpuData.class)
public abstract class DynamicGpuDataM {

    @Shadow @Final private static Vector4fc WHITE;
    @Shadow @Final private static Vector3fc NO_OFFSET;
    @Shadow @Final private static Matrix4fc IDENTITY_TEXTURE_TRANSFORM;
    @Shadow @Final private DynamicGpuDataStorageMapped<DynamicGpuData.Transform> transforms;

    @Shadow public abstract GpuBufferSlice writeTransform(DynamicGpuData.Transform transform);

    @Unique private Matrix4f lomka$scratchMv;
    @Unique private Vector4f lomka$scratchCm;
    @Unique private Vector3f lomka$scratchMo;
    @Unique private Matrix4f lomka$scratchTm;
    @Unique private DynamicGpuData.Transform lomka$scratchTransform;

    @Unique
    private GpuBufferSlice lomka$writeDirect(
            Matrix4fc modelView,
            Vector4fc colorModulator,
            Vector3fc modelOffset,
            Matrix4fc textureMatrix
    ) {
        if (this.transforms instanceof IDynamicGpuData writer) {
            if (this.lomka$scratchTransform == null) {
                this.lomka$scratchMv = new Matrix4f();
                this.lomka$scratchCm = new Vector4f();
                this.lomka$scratchMo = new Vector3f();
                this.lomka$scratchTm = new Matrix4f();
                this.lomka$scratchTransform = new DynamicGpuData.Transform(
                        this.lomka$scratchMv, this.lomka$scratchCm, this.lomka$scratchMo, this.lomka$scratchTm);
            }
            return writer.lomka$writeTransform(
                    modelView, colorModulator, modelOffset, textureMatrix,
                    this.lomka$scratchMv, this.lomka$scratchCm, this.lomka$scratchMo, this.lomka$scratchTm,
                    this.lomka$scratchTransform
            );
        }
        return this.writeTransform(new DynamicGpuData.Transform(modelView, colorModulator, modelOffset, textureMatrix));
    }

    /**
     * @author Starlev
     * @reason Writes the transform uniform directly through a reusable scratch record without per-call matrix allocations.
     */
    @Overwrite
    public GpuBufferSlice writeTransform(Matrix4f modelView) {
        return this.lomka$writeDirect(modelView, WHITE, NO_OFFSET, IDENTITY_TEXTURE_TRANSFORM);
    }

    /**
     * @author Starlev
     * @reason Writes the transform uniform directly through a reusable scratch record without per-call matrix allocations.
     */
    @Overwrite
    public GpuBufferSlice writeTransform(Matrix4f modelView, Vector4f colorModulator) {
        return this.lomka$writeDirect(modelView, colorModulator, NO_OFFSET, IDENTITY_TEXTURE_TRANSFORM);
    }

    /**
     * @author Starlev
     * @reason Writes the transform uniform directly through a reusable scratch record without per-call matrix allocations.
     */
    @Overwrite
    public GpuBufferSlice writeTransform(Matrix4f modelView, Matrix4f textureMatrix) {
        return this.lomka$writeDirect(modelView, WHITE, NO_OFFSET, textureMatrix);
    }

    /**
     * @author Starlev
     * @reason Writes the transform uniform directly through a reusable scratch record without per-call matrix allocations.
     */
    @Overwrite
    public GpuBufferSlice writeTransform(Matrix4f modelView, Vector4f colorModulator, Vector3f modelOffset, Matrix4f textureMatrix) {
        return this.lomka$writeDirect(modelView, colorModulator, modelOffset, textureMatrix);
    }
}
