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

import net.minecraft.core.component.DataComponentMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Lowers the {@link DataComponentMap.Builder} switchover threshold from
 * {@code Reference2ObjectArrayMap} (linear scan) to {@code Reference2ObjectOpenHashMap} (O(1))
 * from 8 to 4 components, speeding up {@code ItemStack.get} on typical 4–7 component stacks.
 */
@Mixin(DataComponentMap.Builder.class)
public abstract class DataComponentMap_BuilderM {

    @ModifyConstant(method = "buildFromMapTrusted", constant = @Constant(intValue = 8))
    private static int lomka$lowerHashThreshold(int vanillaThreshold) {
        return 4;
    }
}
