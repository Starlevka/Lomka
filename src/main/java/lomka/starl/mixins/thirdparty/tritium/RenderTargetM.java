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

package lomka.starl.mixins.thirdparty.tritium;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import org.lwjgl.opengl.GL30;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces vanilla's blit-shader present with a single hardware framebuffer copy. */
@Mixin(RenderTarget.class)
public abstract class RenderTargetM {

    /** One driver blit call replaces the whole quad + blit-shader present path: removes per-frame. */
    @Inject(
            method = "_blitToScreen",
            at = @At("HEAD"),
            cancellable = true
    )
    private void lomka$fastBlit(int width, int height, boolean disableBlend, CallbackInfo ci) {
        if (!disableBlend) {
            return;
        }

        RenderTarget self = (RenderTarget) (Object) this;

        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, self.frameBufferId);
        //? if <1.21 {
        GL30.glBlitFramebuffer(0, 0, self.viewWidth, self.viewHeight, 0, 0, width, height, GL30.GL_COLOR_BUFFER_BIT, GL30.GL_NEAREST);
        //?} else {
        /*GL30.glBlitFramebuffer(0, 0, self.width, self.height, 0, 0, width, height, GL30.GL_COLOR_BUFFER_BIT, GL30.GL_NEAREST);
        *///?}
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, 0);

        ci.cancel();
    }
}
