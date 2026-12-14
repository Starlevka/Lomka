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

package lomka.starl.mixins.alloc.render.submit_pools;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import lomka.starl.common.render.pools.RenderSnapshotPool;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Covers the custom-geometry pose copy that lives outside {@code SubmitNodeCollection}. */
@Mixin(CustomFeatureRenderer.Storage.class)
public abstract class CustomFeatureRendererM {

    @Unique private RenderSnapshotPool.Pose lomka$posePool;

    @WrapOperation(
        method = "add",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;copy()Lcom/mojang/blaze3d/vertex/PoseStack$Pose;")
    )
    private PoseStack.Pose lomka$customGeometryPose(PoseStack.Pose source, Operation<PoseStack.Pose> original) {
        RenderSnapshotPool.Pose pool = this.lomka$posePool;
        if (pool == null) {
            this.lomka$posePool = pool = new RenderSnapshotPool.Pose();
        }
        return pool.acquire(source);
    }

    @Inject(method = "clear", at = @At("HEAD"))
    private void lomka$resetPool(CallbackInfo ci) {
        if (this.lomka$posePool != null) {
            this.lomka$posePool.reset();
        }
    }
}
