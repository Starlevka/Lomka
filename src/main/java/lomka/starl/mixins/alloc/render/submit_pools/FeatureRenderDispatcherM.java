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

import lomka.starl.common.render.pools.ISubmitNodePools;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Rewinds the submission pools after a prepared frame has been fully executed. */
@Mixin(FeatureRenderDispatcher.PreparedFrame.class)
public abstract class FeatureRenderDispatcherM {

    @Shadow private SubmitNodeStorage submitNodeStorage;
    @Unique private SubmitNodeStorage lomka$frameStorage;

    @Inject(method = "close", at = @At("HEAD"))
    private void lomka$captureStorage(CallbackInfo ci) {
        this.lomka$frameStorage = this.submitNodeStorage;
    }

    @Inject(method = "close", at = @At("RETURN"))
    private void lomka$resetPools(CallbackInfo ci) {
        SubmitNodeStorage storage = this.lomka$frameStorage;
        this.lomka$frameStorage = null;
        if (storage == null) return;

        for (SubmitNodeCollection collection : storage.getSubmitsPerOrder().values()) {
            ((ISubmitNodePools) (Object) collection).lomka$resetPools();
        }
    }
}