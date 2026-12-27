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

package lomka.starl.mixins.render.textures.atlas;

import java.util.List;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Skips redundant atlas render passes for interpolated sprites when the current frame, next frame,
 * and quantized blend factor are unchanged (or when blending a frame with itself).
 */
@Mixin(SpriteContents.AnimationState.class)
public abstract class SpriteContents_AnimationStateM {

    @Shadow private int frame;
    @Shadow private int subFrame;
    @Shadow @Final private SpriteContents.AnimatedTexture animationInfo;
    @Shadow private boolean isDirty;

    @Unique private boolean lomka$interpDirty = true;
    @Unique private int lomka$lastCur = -1;
    @Unique private int lomka$lastNext = -1;
    @Unique private int lomka$lastProgress = -1;

    @Inject(method = "tick", at = @At("RETURN"))
    private void lomka$updateInterpolationDirty(CallbackInfo ci) {
        if (!this.animationInfo.interpolateFrames) {
            return;
        }
        List<SpriteContents.FrameInfo> frames = this.animationInfo.frames;
        int size = frames.size();
        if (size == 0) {
            this.lomka$interpDirty = false;
            return;
        }
        SpriteContents.FrameInfo current = frames.get(this.frame);
        int cur = current.index();
        int next = frames.get((this.frame + 1) % size).index();
        int progress = (int) (((float) this.subFrame / (float) current.time()) * 1000.0F);
        this.lomka$interpDirty = (cur != this.lomka$lastCur)
                || (cur != next && (next != this.lomka$lastNext || progress != this.lomka$lastProgress));
    }

    @Inject(method = "needsToDraw", at = @At("RETURN"), cancellable = true)
    private void lomka$skipUnchangedInterpolation(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && !this.isDirty && this.animationInfo.interpolateFrames && !this.lomka$interpDirty) {
            cir.setReturnValue(false);
        }
    }

    // Records the snapshot drawn to the atlas without mutating lomka$interpDirty so repeated
    // needsToDraw() queries across mip levels stay consistent within the same tick.
    @Inject(method = "drawToAtlas", at = @At("RETURN"))
    private void lomka$recordDrawnFrame(CallbackInfo ci) {
        if (!this.animationInfo.interpolateFrames) {
            return;
        }
        List<SpriteContents.FrameInfo> frames = this.animationInfo.frames;
        int size = frames.size();
        if (size == 0) {
            return;
        }
        SpriteContents.FrameInfo current = frames.get(this.frame);
        this.lomka$lastCur = current.index();
        this.lomka$lastNext = frames.get((this.frame + 1) % size).index();
        this.lomka$lastProgress = (int) (((float) this.subFrame / (float) current.time()) * 1000.0F);
    }
}
