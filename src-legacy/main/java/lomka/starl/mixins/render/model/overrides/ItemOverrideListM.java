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

package lomka.starl.mixins.render.model.overrides;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lomka.starl.common.render.model.CompiledItemOverrides;
import net.minecraft.client.renderer.block.model.ItemOverride;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.IItemPropertyGetter;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Compiles {@link ItemOverrideList} lookups into dominance-pruned binary search for
 * single-property lists, a bounded direct-mapped cache for large multi-property lists,
 * and lazy per-property evaluation for small multi-property lists.
 */
@Mixin(ItemOverrideList.class)
public abstract class ItemOverrideListM {

    @Shadow @Final private List<ItemOverride> overrides;

    @Unique private CompiledItemOverrides lomka$compiled;

    @Inject(method = "applyOverride", at = @At("HEAD"), cancellable = true)
    private void lomka$applyOverrideFast(
            ItemStack stack,
            World world,
            EntityLivingBase entity,
            CallbackInfoReturnable<ResourceLocation> cir) {
        if (this.overrides.isEmpty()) {
            return;
        }
        CompiledItemOverrides compiled = this.lomka$compiled;
        if (compiled == null) {
            compiled = this.lomka$buildCompiled();
            this.lomka$compiled = compiled;
        }
        int mode = compiled.mode;
        if (mode == CompiledItemOverrides.MODE_SKIP) {
            return;
        }

        Item item = stack.getItem();
        Object[] props = compiled.properties;
        Object result;
        if (mode == CompiledItemOverrides.MODE_SINGLE) {
            IItemPropertyGetter getter = item.getPropertyGetter((ResourceLocation) props[0]);
            if (getter == null) {
                cir.setReturnValue(null);
                return;
            }
            result = compiled.lookupSingle(getter.apply(stack, world, entity), false);
        } else if (mode == CompiledItemOverrides.MODE_CACHED) {
            int propCount = props.length;
            float[] values = CompiledItemOverrides.acquireScratch(propCount);
            long missingMask = 0L;
            for (int p = 0; p < propCount; p++) {
                IItemPropertyGetter getter = item.getPropertyGetter((ResourceLocation) props[p]);
                if (getter == null) {
                    missingMask |= 1L << p;
                } else {
                    values[p] = getter.apply(stack, world, entity);
                }
            }
            result = compiled.lookupCached(values, missingMask, propCount);
        } else {
            result = lomka$evalFlat(compiled, item, stack, world, entity);
        }

        cir.setReturnValue(result == CompiledItemOverrides.NO_MATCH ? null : (ResourceLocation) result);
    }

    @Unique
    private static Object lomka$evalFlat(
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

    @Unique
    private CompiledItemOverrides lomka$buildCompiled() {
        List<ItemOverride> raw = this.overrides;
        int overrideCount = raw.size();
        Map<ResourceLocation, Integer> propToIndex = new HashMap<ResourceLocation, Integer>();
        List<ResourceLocation> propsList = new ArrayList<ResourceLocation>();
        int totalMatchers = 0;

        for (int i = 0; i < overrideCount; i++) {
            Map<ResourceLocation, Float> map = ((ItemOverrideA) raw.get(i)).lomka$getMapResourceValues();
            if (map == null) {
                return CompiledItemOverrides.SKIP;
            }
            totalMatchers += map.size();
            for (Map.Entry<ResourceLocation, Float> entry : map.entrySet()) {
                ResourceLocation key = entry.getKey();
                if (entry.getValue() == null) {
                    return CompiledItemOverrides.SKIP;
                }
                if (!propToIndex.containsKey(key)) {
                    propToIndex.put(key, Integer.valueOf(propsList.size()));
                    propsList.add(key);
                }
            }
        }

        int[] flatPropIdx = new int[totalMatchers];
        float[] flatThresholds = new float[totalMatchers];
        int[] offsets = new int[overrideCount + 1];
        Object[] models = new Object[overrideCount];
        int pos = 0;

        for (int i = 0; i < overrideCount; i++) {
            offsets[i] = pos;
            ItemOverride o = raw.get(i);
            models[i] = o.getLocation();
            Map<ResourceLocation, Float> map = ((ItemOverrideA) o).lomka$getMapResourceValues();
            for (Map.Entry<ResourceLocation, Float> entry : map.entrySet()) {
                flatPropIdx[pos] = propToIndex.get(entry.getKey()).intValue();
                flatThresholds[pos] = entry.getValue().floatValue();
                pos++;
            }
        }
        offsets[overrideCount] = pos;

        return CompiledItemOverrides.compile(
                propsList.toArray(new Object[propsList.size()]),
                flatPropIdx,
                flatThresholds,
                offsets,
                models);
    }
}
//$ end
