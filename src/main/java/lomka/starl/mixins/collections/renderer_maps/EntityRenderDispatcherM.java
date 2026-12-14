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

import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the Guava {@code ImmutableMap} backing {@link EntityRenderDispatcher#renderers} with a
 * {@link Reference2ObjectOpenHashMap} keyed by singleton {@code EntityType} identity.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherM {

    @SuppressWarnings("rawtypes")
    @Shadow private Map renderers;

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Inject(method = "onResourceManagerReload", at = @At("TAIL"))
    private void lomka$useIdentityMap(CallbackInfo ci) {
        if (this.renderers != null && !(this.renderers instanceof Reference2ObjectOpenHashMap)) {
            this.renderers = new Reference2ObjectOpenHashMap(this.renderers, 0.5F);
        }
    }
}
