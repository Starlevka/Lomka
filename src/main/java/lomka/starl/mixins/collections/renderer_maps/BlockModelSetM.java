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

package lomka.starl.mixins.collections.renderer_maps;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces {@code BlockModelSet}'s {@code HashMap} with an {@link IdentityHashMap} for singleton {@link BlockState} keys. */
@Mixin(targets = "net.minecraft.client.renderer.block.BlockModelSet")
public abstract class BlockModelSetM {

    @Shadow @Final @Mutable private Map<BlockState, ?> blockModelByStateCache;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void lomka$useIdentityCache(CallbackInfo ci) {
        if (this.blockModelByStateCache != null && !(this.blockModelByStateCache instanceof IdentityHashMap)) {
            this.blockModelByStateCache = new IdentityHashMap<>(this.blockModelByStateCache);
        }
    }
}
