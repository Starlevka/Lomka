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

package lomka.starl.mixins.render.animation.keyframe;

import net.minecraft.client.animation.KeyframeAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Skips {@code KeyframeAnimation#apply(long, float)} when {@code targetScale == 0.0F}. */
@Mixin(KeyframeAnimation.class)
public abstract class KeyframeAnimationM {

    @Inject(method = "apply(JF)V", at = @At("HEAD"), cancellable = true)
    private void lomka$skipZeroScale(long millisSinceStart, float targetScale, CallbackInfo ci) {
        if (targetScale == 0.0F) {
            ci.cancel();
        }
    }
}
