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

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import lomka.starl.common.render.gpu.IDynamicGpuData;
import net.minecraft.client.renderer.DynamicUniformStorage;
import net.minecraft.client.renderer.DynamicUniforms;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Reuses a single mutable transform record per {@link DynamicUniforms} instance so {@code writeTransform} delegates without allocating. */
@Mixin(DynamicUniforms.class)
public abstract class DynamicUniformsM {

    @Shadow @Final private DynamicUniformStorage<DynamicUniforms.Transform> transforms;
    //? if >=26.2 {
    /*@Shadow @Final private static Vector4fc WHITE;
    @Shadow @Final private static Vector3fc NO_OFFSET;
    @Shadow @Final private static Matrix4fc IDENTITY_TEXTURE_TRANSFORM;*/
    //?}

    @Unique private Matrix4f lomka$scratchMv;
    @Unique private Vector4f lomka$scratchCm;
    @Unique private Vector3f lomka$scratchMo;
    @Unique private Matrix4f lomka$scratchTm;
    @Unique private DynamicUniforms.Transform lomka$scratchTransform;

    @Unique
    private void lomka$initScratch() {
        this.lomka$scratchMv = new Matrix4f();
        this.lomka$scratchCm = new Vector4f();
        this.lomka$scratchMo = new Vector3f();
        this.lomka$scratchTm = new Matrix4f();
        //? if <1.21.11 {
        /*this.lomka$scratchTransform = new DynamicUniforms.Transform(
                this.lomka$scratchMv, this.lomka$scratchCm, this.lomka$scratchMo, this.lomka$scratchTm, 1.0F);*/
        //?} else {
        this.lomka$scratchTransform = new DynamicUniforms.Transform(
                this.lomka$scratchMv, this.lomka$scratchCm, this.lomka$scratchMo, this.lomka$scratchTm);
        //?}
    }

    @Unique
    private GpuBufferSlice lomka$writeDirect(
            Matrix4fc modelView,
            Vector4fc colorModulator,
            Vector3fc modelOffset,
            Matrix4fc textureMatrix
            //? if <1.21.11 {
            /*, float lineWidth*/
            //?}
    ) {
        if (this.transforms instanceof IDynamicGpuData writer) {
            if (this.lomka$scratchTransform == null) {
                this.lomka$initScratch();
            }
            return writer.lomka$writeTransform(
                    modelView,
                    colorModulator,
                    modelOffset,
                    textureMatrix,
                    //? if <1.21.11 {
                    /*lineWidth,*/
                    //?}
                    this.lomka$scratchMv,
                    this.lomka$scratchCm,
                    this.lomka$scratchMo,
                    this.lomka$scratchTm,
                    this.lomka$scratchTransform
            );
        }
        //? if <1.21.11 {
        /*return this.transforms.writeUniform(new DynamicUniforms.Transform(
                new Matrix4f(modelView), new Vector4f(colorModulator), new Vector3f(modelOffset), new Matrix4f(textureMatrix), lineWidth));*/
        //?} else {
        return this.transforms.writeUniform(new DynamicUniforms.Transform(
                new Matrix4f(modelView), new Vector4f(colorModulator), new Vector3f(modelOffset), new Matrix4f(textureMatrix)));
        //?}
    }

    //? if >=26.2 {
    /*@Inject(method = "writeTransform(Lorg/joml/Matrix4f;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;", at = @At("HEAD"), cancellable = true)
    private void lomka$writeTransform1(Matrix4f modelView, CallbackInfoReturnable<GpuBufferSlice> cir) {
        cir.setReturnValue(this.lomka$writeDirect(modelView, WHITE, NO_OFFSET, IDENTITY_TEXTURE_TRANSFORM));
    }

    @Inject(method = "writeTransform(Lorg/joml/Matrix4f;Lorg/joml/Vector4f;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;", at = @At("HEAD"), cancellable = true)
    private void lomka$writeTransform2(Matrix4f modelView, Vector4f colorModulator, CallbackInfoReturnable<GpuBufferSlice> cir) {
        cir.setReturnValue(this.lomka$writeDirect(modelView, colorModulator, NO_OFFSET, IDENTITY_TEXTURE_TRANSFORM));
    }

    @Inject(method = "writeTransform(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;", at = @At("HEAD"), cancellable = true)
    private void lomka$writeTransform3(Matrix4f modelView, Matrix4f textureMatrix, CallbackInfoReturnable<GpuBufferSlice> cir) {
        cir.setReturnValue(this.lomka$writeDirect(modelView, WHITE, NO_OFFSET, textureMatrix));
    }

    @Inject(method = "writeTransform(Lorg/joml/Matrix4f;Lorg/joml/Vector4f;Lorg/joml/Vector3f;Lorg/joml/Matrix4f;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;", at = @At("HEAD"), cancellable = true)
    private void lomka$writeTransform4(Matrix4f modelView, Vector4f colorModulator, Vector3f modelOffset, Matrix4f textureMatrix, CallbackInfoReturnable<GpuBufferSlice> cir) {
        cir.setReturnValue(this.lomka$writeDirect(modelView, colorModulator, modelOffset, textureMatrix));
    }*/
    //?} else if >=1.21.11 {
    @Inject(method = "writeTransform", at = @At("HEAD"), cancellable = true)
    private void lomka$writeTransform(
            Matrix4fc modelView,
            Vector4fc colorModulator,
            Vector3fc modelOffset,
            Matrix4fc textureMatrix,
            CallbackInfoReturnable<GpuBufferSlice> cir
    ) {
        cir.setReturnValue(this.lomka$writeDirect(modelView, colorModulator, modelOffset, textureMatrix));
    }
    //?} else {
    /*@Inject(method = "writeTransform", at = @At("HEAD"), cancellable = true)
    private void lomka$writeTransform(
            Matrix4fc modelView,
            Vector4fc colorModulator,
            Vector3fc modelOffset,
            Matrix4fc textureMatrix,
            float lineWidth,
            CallbackInfoReturnable<GpuBufferSlice> cir
    ) {
        cir.setReturnValue(this.lomka$writeDirect(modelView, colorModulator, modelOffset, textureMatrix, lineWidth));
    }*/
    //?}
}
