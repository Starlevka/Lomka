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

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.resources.model.ModelManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces {@code HashMap} instances backing {@link ModelManager#bakedItemStackModels} and
 * {@link ModelManager#itemProperties} with {@link Object2ObjectOpenHashMap} (load factor 0.5).
 */
@Mixin(ModelManager.class)
public abstract class ModelManagerM {

    @SuppressWarnings("rawtypes")
    @Shadow private Map bakedItemStackModels;

    @SuppressWarnings("rawtypes")
    @Shadow private Map itemProperties;

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Inject(method = "apply", at = @At("TAIL"))
    private void lomka$useOpenHashItemMaps(CallbackInfo ci) {
        if (this.bakedItemStackModels instanceof HashMap && !this.bakedItemStackModels.isEmpty()) {
            this.bakedItemStackModels = new Object2ObjectOpenHashMap(this.bakedItemStackModels, 0.5F);
        }
        if (this.itemProperties instanceof HashMap && !this.itemProperties.isEmpty()) {
            this.itemProperties = new Object2ObjectOpenHashMap(this.itemProperties, 0.5F);
        }
    }
}
