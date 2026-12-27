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

package lomka.starl.mixins.collections.component_maps;

import it.unimi.dsi.fastutil.objects.Reference2ObjectArrayMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.minecraft.core.component.PatchedDataComponentMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Upgrades {@link PatchedDataComponentMap#patch} from {@link Reference2ObjectArrayMap} to
 * {@link Reference2ObjectOpenHashMap} when a stack's mutable patch reaches 4 or more entries.
 */
@Mixin(PatchedDataComponentMap.class)
public abstract class PatchedDataComponentMapM {

    @SuppressWarnings("rawtypes")
    @Shadow private Reference2ObjectMap patch;

    @Shadow private boolean copyOnWrite;

    // Inject at NEW inside copyOnWrite branch so HEAD change-trackers (e.g. Lithium) always execute first.
    @SuppressWarnings({"rawtypes", "unchecked"})
    @Inject(
        method = "ensureMapOwnership",
        at = @At(
            value = "NEW",
            target = "(Lit/unimi/dsi/fastutil/objects/Reference2ObjectMap;)Lit/unimi/dsi/fastutil/objects/Reference2ObjectArrayMap;"
        ),
        cancellable = true
    )
    private void lomka$copyLargePatchAsOpenHash(CallbackInfo ci) {
        if (this.patch.size() >= 4) {
            this.patch = new Reference2ObjectOpenHashMap(this.patch, 0.5F);
            this.copyOnWrite = false;
            ci.cancel();
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Inject(
        method = {
            "applyPatch(Lnet/minecraft/core/component/DataComponentPatch;)V",
            "restorePatch"
        },
        at = @At("RETURN")
    )
    private void lomka$upgradePatchOnBulkWrite(CallbackInfo ci) {
        if (this.patch.size() >= 4 && this.patch instanceof Reference2ObjectArrayMap) {
            this.patch = new Reference2ObjectOpenHashMap(this.patch, 0.5F);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Inject(
        method = {
            "set(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;",
            "remove"
        },
        at = @At("RETURN")
    )
    private void lomka$upgradePatchOnEntryWrite(CallbackInfoReturnable<?> cir) {
        if (this.patch.size() >= 4 && this.patch instanceof Reference2ObjectArrayMap) {
            this.patch = new Reference2ObjectOpenHashMap(this.patch, 0.5F);
        }
    }
}
