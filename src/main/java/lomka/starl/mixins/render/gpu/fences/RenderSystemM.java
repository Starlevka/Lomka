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

package lomka.starl.mixins.render.gpu.fences;

import com.mojang.blaze3d.systems.RenderSystem;
import lomka.starl.common.render.gpu.GlFrameTimeline;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Seals the active OpenGL frame fence epoch once frame presentation and end-of-frame ring rotations finish. */
@Mixin(RenderSystem.class)
public abstract class RenderSystemM {

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void lomka$markFenceTimelineActive(CallbackInfo ci) {
        GlFrameTimeline.markFrameHookActive();
    }

    @Inject(method = "flipFrame", at = @At("RETURN"))
    private static void lomka$sealFrameEpoch(CallbackInfo ci) {
        GlFrameTimeline.endFrame();
    }
}
