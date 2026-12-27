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

import lomka.starl.common.render.model.CompiledItemOverrides;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.item.ItemPropertyFunction;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
//? if <1.21 {
/*import net.minecraft.world.item.Item;*/
//?}
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Compiles {@link ItemOverrides} into dominance-pruned binary search for single-property lists
 * and a bounded direct-mapped cache for large multi-property lists.
 */
@Mixin(ItemOverrides.class)
public abstract class ItemOverridesM {

    @Shadow @Final private ItemOverrides.BakedOverride[] overrides;
    @Shadow @Final private ResourceLocation[] properties;

    @Unique private CompiledItemOverrides lomka$compiled;

    @Inject(method = "resolve", at = @At("HEAD"), cancellable = true)
    private void lomka$resolveFast(
            BakedModel baseModel,
            ItemStack stack,
            ClientLevel level,
            LivingEntity entity,
            int seed,
            CallbackInfoReturnable<BakedModel> cir) {
        if (this.overrides.length == 0) {
            return;
        }
        CompiledItemOverrides compiled = this.lomka$compiled;
        if (compiled == null) {
            compiled = this.lomka$buildCompiled();
            this.lomka$compiled = compiled;
        }
        if (compiled == CompiledItemOverrides.SKIP) {
            return;
        }

        //? if <1.21 {
        /*Item item = stack.getItem();*/
        //?}
        Object result;
        if (compiled.isSingleProp()) {
            ResourceLocation prop = this.properties[compiled.singlePropIndex()];
            //? if >=1.21 {
            ItemPropertyFunction fn = ItemProperties.getProperty(stack, prop);
            //?} else {
            /*ItemPropertyFunction fn = ItemProperties.getProperty(item, prop);*/
            //?}
            float value = fn != null ? fn.call(stack, level, entity, seed) : Float.NEGATIVE_INFINITY;
            result = compiled.lookupSingle(value);
        } else {
            int propCount = this.properties.length;
            float[] values = CompiledItemOverrides.acquireScratch(propCount);
            for (int p = 0; p < propCount; p++) {
                //? if >=1.21 {
                ItemPropertyFunction fn = ItemProperties.getProperty(stack, this.properties[p]);
                //?} else {
                /*ItemPropertyFunction fn = ItemProperties.getProperty(item, this.properties[p]);*/
                //?}
                values[p] = fn != null ? fn.call(stack, level, entity, seed) : Float.NEGATIVE_INFINITY;
            }
            result = compiled.lookupCached(values, propCount);
        }

        cir.setReturnValue(result == CompiledItemOverrides.SELF ? baseModel : (BakedModel) result);
    }

    @Unique
    private CompiledItemOverrides lomka$buildCompiled() {
        ItemOverrides.BakedOverride[] rawOverrides = this.overrides;
        int overrideCount = rawOverrides.length;
        int totalMatchers = 0;
        for (int i = 0; i < overrideCount; i++) {
            totalMatchers += rawOverrides[i].matchers.length;
        }

        int[] flatPropIdx = new int[totalMatchers];
        float[] flatThresholds = new float[totalMatchers];
        int[] offsets = new int[overrideCount + 1];
        Object[] models = new Object[overrideCount];

        int pos = 0;
        for (int i = 0; i < overrideCount; i++) {
            offsets[i] = pos;
            ItemOverrides.BakedOverride o = rawOverrides[i];
            models[i] = o.model != null ? o.model : CompiledItemOverrides.SELF;
            ItemOverrides.PropertyMatcher[] ms = o.matchers;
            for (int j = 0; j < ms.length; j++) {
                flatPropIdx[pos] = ms[j].index;
                flatThresholds[pos] = ms[j].value;
                pos++;
            }
        }
        offsets[overrideCount] = pos;

        return CompiledItemOverrides.compile(
                this.properties.length,
                flatPropIdx,
                flatThresholds,
                offsets,
                models);
    }
}
