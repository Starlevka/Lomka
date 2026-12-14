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

package lomka.starl.mixins.world.entity.ai;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Replaces the default 16-entry fastutil collections in {@link AttributeMap} with compact
 * initial capacities to reduce per-entity heap allocations.
 */
@Mixin(AttributeMap.class)
public abstract class AttributeMapM {

    @SuppressWarnings("rawtypes")
    @Redirect(
        method = "<init>",
        at = @At(value = "NEW", target = "()Lit/unimi/dsi/fastutil/objects/Object2ObjectOpenHashMap;"),
        require = 0
    )
    private static Object2ObjectOpenHashMap lomka$compactAttributesMap() {
        return new Object2ObjectOpenHashMap(2);
    }

    @SuppressWarnings("rawtypes")
    @Redirect(
        method = "<init>",
        at = @At(value = "NEW", target = "()Lit/unimi/dsi/fastutil/objects/ObjectOpenHashSet;"),
        require = 0
    )
    private static ObjectOpenHashSet lomka$compactDirtyAttributeSets() {
        return new ObjectOpenHashSet(0);
    }
}
