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
import lomka.starl.common.render.pools.RenderSnapshotPool;
import net.minecraft.client.renderer.feature.NameTagFeatureRenderer;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Covers the name-tag matrix copy that lives outside {@code SubmitNodeCollection}. */
@Mixin(NameTagFeatureRenderer.Storage.class)
public abstract class NameTagFeatureRendererM {

    @Unique private RenderSnapshotPool.Matrix lomka$matrixPool;

    @WrapOperation(
        method = "add",
        at = @At(value = "NEW", target = "(Lorg/joml/Matrix4fc;)Lorg/joml/Matrix4f;", remap = false)
    )
    private Matrix4f lomka$nameTagMatrix(Matrix4fc source, Operation<Matrix4f> original) {
        RenderSnapshotPool.Matrix pool = this.lomka$matrixPool;
        if (pool == null) {
            this.lomka$matrixPool = pool = new RenderSnapshotPool.Matrix();
        }
        return pool.acquire(source);
    }

    @Inject(method = "clear", at = @At("HEAD"))
    private void lomka$resetPool(CallbackInfo ci) {
        if (this.lomka$matrixPool != null) {
            this.lomka$matrixPool.reset();
        }
    }
}
