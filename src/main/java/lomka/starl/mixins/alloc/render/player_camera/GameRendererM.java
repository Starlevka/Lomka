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

package lomka.starl.mixins.alloc.render.player_camera;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.LevelRenderState;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Reuses {@code CameraRenderState.orientation} instead of allocating a new {@link Quaternionf} every frame. */
@Mixin(GameRenderer.class)
public abstract class GameRendererM {

    @Shadow @Final private LevelRenderState levelRenderState;

    @WrapOperation(
        method = "extractCamera",
        at = @At(value = "NEW", target = "(Lorg/joml/Quaternionfc;)Lorg/joml/Quaternionf;")
    )
    private Quaternionf lomka$reuseOrientation(Quaternionfc source, Operation<Quaternionf> original) {
        Quaternionf target = this.levelRenderState.cameraRenderState.orientation;
        return target != null ? target.set(source) : original.call(source);
    }
}