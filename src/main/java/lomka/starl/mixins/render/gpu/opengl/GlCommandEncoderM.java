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

package lomka.starl.mixins.render.gpu.opengl;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
//? if >=26.3 {
/*import com.mojang.renderpearl.backend.opengl.GlTexture;
*///? } else if >=26.1 {
/*import com.mojang.blaze3d.opengl.GlTexture;
*///? } else {
import com.mojang.blaze3d.opengl.GlCommandEncoder;
import com.mojang.blaze3d.opengl.GlTexture;
//?}
//? if >=1.21.11 {
import java.util.Arrays;
import org.lwjgl.opengl.GL33C;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?}
import lomka.starl.common.render.gpu.IGlTexture;
import net.minecraft.SharedConstants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Caches bound samplers, deduplicates texture mip parameters, and skips blit glGetError stalls. */
//? if >=26.3 {
/*@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")*/
//? } else if >=26.1 {
/*@Mixin(targets = "com.mojang.blaze3d.opengl.GlCommandEncoder")*/
//? } else {
@Mixin(GlCommandEncoder.class)
//?}
public abstract class GlCommandEncoderM {

    //? if >=1.21.11 {
    @Unique private int[] lomka$passBoundSamplers;

    //? if >=26.2 && <26.3 {
    /*@Unique private boolean lomka$drawBuffersSet;*/
    //?}

    @Unique
    private int[] lomka$samplerCache() {
        int[] cache = this.lomka$passBoundSamplers;
        if (cache == null) {
            cache = new int[16];
            Arrays.fill(cache, -1);
            this.lomka$passBoundSamplers = cache;
        }
        return cache;
    }

    @Inject(method = "createRenderPass", at = @At("HEAD"))
    private void lomka$resetPassStateOnCreate(final CallbackInfoReturnable<?> cir) {
        if (this.lomka$passBoundSamplers != null) {
            Arrays.fill(this.lomka$passBoundSamplers, -1);
        }
        //? if >=26.2 && <26.3 {
        /*this.lomka$drawBuffersSet = false;*/
        //?}
    }

    //? if >=26.2 {
    /*@Inject(method = "submitRenderPass", at = @At("RETURN"))*/
    //? } else {
    @Inject(method = "finishRenderPass", at = @At("RETURN"))
    //?}
    private void lomka$resetPassStateOnEnd(final CallbackInfo ci) {
        if (this.lomka$passBoundSamplers != null) {
            Arrays.fill(this.lomka$passBoundSamplers, -1);
        }
        //? if >=26.2 && <26.3 {
        /*this.lomka$drawBuffersSet = false;*/
        //?}
    }

    //? if >=26.3 {
    /*@WrapOperation(
        method = "setupDraw",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glBindSampler(II)V", remap = false)
    )*/
    //? } else {
    @WrapOperation(
        method = "trySetup",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glBindSampler(II)V", remap = false)
    )
    //?}
    private void lomka$dedupPassSamplerBind(final int unit, final int sampler, final Operation<Void> original) {
        int[] cache = this.lomka$samplerCache();
        if (unit >= 0 && unit < cache.length) {
            if (cache[unit] == sampler) {
                return;
            }
            original.call(unit, sampler);
            cache[unit] = sampler;
            return;
        }
        original.call(unit, sampler);
    }
    //?}

    //? if >=26.4 {
    /*@WrapOperation(
        method = "setupDraw",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glTexParameteri(III)V", remap = false)
    )*/
    //? } else if >=26.3 {
    /*@WrapOperation(
        method = "setupDraw",
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_texParameter(III)V")
    )*/
    //? } else {
    @WrapOperation(
        method = "trySetup",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/opengl/GlStateManager;_texParameter(III)V")
    )
    //?}
    private void lomka$dedupTextureMipParams(
            final int target,
            final int name,
            final int value,
            final Operation<Void> original,
            @Local final GlTexture texture
    ) {
        IGlTexture cached = (IGlTexture) texture;
        if (name == 33084) {
            if (cached.lomka$getCachedBaseMipLevel() == value) {
                return;
            }
            original.call(target, name, value);
            cached.lomka$setCachedBaseMipLevel(value);
            return;
        } else if (name == 33085) {
            if (cached.lomka$getCachedMaxMipLevel() == value) {
                return;
            }
            original.call(target, name, value);
            cached.lomka$setCachedMaxMipLevel(value);
            return;
        }
        original.call(target, name, value);
    }

    //? if >=26.4 {
    /*@WrapOperation(
        method = "beginSubpass",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glDrawBuffers([I)V", remap = false)
    )
    private void lomka$fastSingleDrawBuffer(final int[] bufs, final Operation<Void> original) {
        if (bufs.length == 1) {
            GL33C.glDrawBuffer(bufs[0]);
        } else if (bufs.length == 0) {
            GL33C.glDrawBuffer(0);
        } else {
            original.call(bufs);
        }
    }*/
    //? } else if >=26.3 {
    /*@WrapOperation(
        method = "createRenderPass",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glDrawBuffers([I)V", remap = false)
    )
    private void lomka$fastSingleDrawBuffer(final int[] bufs, final Operation<Void> original) {
        if (bufs.length == 1) {
            GL33C.glDrawBuffer(bufs[0]);
        } else if (bufs.length == 0) {
            GL33C.glDrawBuffer(0);
        } else {
            original.call(bufs);
        }
    }*/
    //? } else if >=26.2 {
    /*@WrapOperation(
        method = "trySetup",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glDrawBuffers([I)V", remap = false)
    )
    private void lomka$dedupAndFastDrawBuffers(final int[] bufs, final Operation<Void> original) {
        if (this.lomka$drawBuffersSet) {
            return;
        }
        if (bufs.length == 1) {
            GL33C.glDrawBuffer(bufs[0]);
        } else if (bufs.length == 0) {
            GL33C.glDrawBuffer(0);
        } else {
            original.call(bufs);
        }
        this.lomka$drawBuffersSet = true;
    }*/
    //?}

    // Skip synchronous glGetError() driver stalls around FBO blits outside dev runs.
    //? if >=26.3 {
    /*@WrapOperation(
        method = "copyTextureToTexture",
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;clearGlErrors()V")
    )*/
    //? } else {
    @WrapOperation(
        method = "copyTextureToTexture",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/opengl/GlStateManager;clearGlErrors()V")
    )
    //?}
    private void lomka$skipBlitClearErrors(final Operation<Void> original) {
        //? if >=26.4 {
        /*if (SharedConstants.USE_DEVONLY) {*/
        //?} else {
        if (SharedConstants.IS_RUNNING_IN_IDE) {
        //?}
            original.call();
        }
    }

    //? if >=26.4 {
    /*@WrapOperation(
        method = "copyTextureToTexture",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glGetError()I", remap = false)
    )*/
    //? } else if >=26.3 {
    /*@WrapOperation(
        method = "copyTextureToTexture",
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_getError()I")
    )*/
    //? } else {
    @WrapOperation(
        method = "copyTextureToTexture",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/opengl/GlStateManager;_getError()I")
    )
    //?}
    private int lomka$skipBlitGetError(final Operation<Integer> original) {
        //? if >=26.4 {
        /*return SharedConstants.USE_DEVONLY ? original.call() : 0;*/
        //?} else {
        return SharedConstants.IS_RUNNING_IN_IDE ? original.call() : 0;
        //?}
    }
}
