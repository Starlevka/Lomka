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

package lomka.starl.mixins.resources.model_warnings;

import com.google.common.collect.Multimap;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import lomka.starl.common.resources.CappedMissingMultimap;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Caps per-model missing-texture and missing-reference warning spam in {@code MaterialBaker}
 * (26.2+) so broken packs do not allocate huge multimaps or stall reload on log I/O.
 */
@Mixin(targets = "net.minecraft.client.resources.model.sprite.MaterialBaker")
public abstract class MaterialBakerM {

    @Unique private static final int LOMKA_MAX_LOGGED_MODELS = 16;

    @Shadow @Final private static Logger LOGGER;

    @SuppressWarnings({"rawtypes", "unchecked"})
    @WrapOperation(
        method = "<init>",
        at = @At(
            value = "INVOKE",
            target = "Lcom/google/common/collect/Multimaps;synchronizedMultimap(Lcom/google/common/collect/Multimap;)Lcom/google/common/collect/Multimap;",
            ordinal = 0
        )
    )
    private static Multimap lomka$capMissingTextures(Multimap multimap, Operation<Multimap> original) {
        // Skip Multimaps.synchronizedMultimap: CappedMissingMultimap already guards all mutations with one lock.
        return CappedMissingMultimap.wrap(multimap, LOGGER, "missing texture", LOMKA_MAX_LOGGED_MODELS);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @WrapOperation(
        method = "<init>",
        at = @At(
            value = "INVOKE",
            target = "Lcom/google/common/collect/Multimaps;synchronizedMultimap(Lcom/google/common/collect/Multimap;)Lcom/google/common/collect/Multimap;",
            ordinal = 1
        )
    )
    private static Multimap lomka$capMissingReferences(Multimap multimap, Operation<Multimap> original) {
        return CappedMissingMultimap.wrap(multimap, LOGGER, "missing texture reference", LOMKA_MAX_LOGGED_MODELS);
    }
}
