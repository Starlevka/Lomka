//$ if >=1.9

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

package lomka.starl.common.render.model;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.IItemPropertyGetter;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

/** Flat lazy item-override evaluator extracted from {@code ItemOverrideListM}. */
public final class ItemOverrideEval {

    private ItemOverrideEval() {}

    public static Object evalFlat(
            CompiledItemOverrides compiled,
            Item item,
            ItemStack stack,
            World world,
            EntityLivingBase entity) {
        Object[] props = compiled.properties;
        float[] values = props.length > 0 ? CompiledItemOverrides.acquireScratch(props.length) : null;
        long evaluatedMask = 0L;
        long missingMask = 0L;
        int[] offsets = compiled.overrideOffsets;
        int[] pIdx = compiled.flatPropIdx;
        float[] thr = compiled.flatThresholds;
        Object[] models = compiled.overrideModels;
        int overrideCount = models.length;
        for (int i = 0; i < overrideCount; i++) {
            int start = offsets[i];
            int end = offsets[i + 1];
            boolean ok = true;
            for (int j = start; j < end; j++) {
                int p = pIdx[j];
                long bit = 1L << p;
                float v;
                if ((evaluatedMask & bit) == 0L) {
                    evaluatedMask |= bit;
                    IItemPropertyGetter getter = item.getPropertyGetter((ResourceLocation) props[p]);
                    if (getter == null) {
                        missingMask |= bit;
                        ok = false;
                        break;
                    }
                    v = getter.apply(stack, world, entity);
                    values[p] = v;
                } else {
                    if ((missingMask & bit) != 0L) {
                        ok = false;
                        break;
                    }
                    v = values[p];
                }
                if (v < thr[j]) {
                    ok = false;
                    break;
                }
            }
            if (ok) {
                return models[i];
            }
        }
        return CompiledItemOverrides.NO_MATCH;
    }
}
//$ end
