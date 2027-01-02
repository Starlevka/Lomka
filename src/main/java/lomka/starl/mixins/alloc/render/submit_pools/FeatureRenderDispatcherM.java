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

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import lomka.starl.common.render.pools.ISubmitNodePools;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Rewinds the submission pools after a prepared frame closes, including on exception paths. */
@Mixin(FeatureRenderDispatcher.PreparedFrame.class)
public abstract class FeatureRenderDispatcherM {

    @Shadow private SubmitNodeStorage submitNodeStorage;

    @WrapMethod(method = "close")
    private void lomka$resetPoolsOnClose(Operation<Void> original) {
        SubmitNodeStorage storage = this.submitNodeStorage;
        try {
            original.call();
        } finally {
            if (storage != null) {
                for (SubmitNodeCollection collection : storage.getSubmitsPerOrder().values()) {
                    ((ISubmitNodePools) (Object) collection).lomka$resetPools();
                }
            }
        }
    }
}