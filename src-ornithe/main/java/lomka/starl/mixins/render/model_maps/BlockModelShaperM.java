//$ if >=1.8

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

package lomka.starl.mixins.render.model_maps;

import java.util.Map;
import lomka.starl.common.render.model.IStateModelId;
import net.minecraft.block.state.BlockState;
import net.minecraft.client.render.model.block.BakedModel;
import net.minecraft.client.resource.model.BlockModelShaper;
import net.minecraft.client.resource.model.ModelManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mirrors {@link BlockModelShaper#bakedModels} into a flat array indexed by per-state IDs. */
@Mixin(BlockModelShaper.class)
public abstract class BlockModelShaperM {

    @Shadow @Final private Map<BlockState, BakedModel> bakedModels;
    @Shadow @Final private ModelManager modelManager;

    @Unique private BakedModel[] lomka$modelsById;
    @Unique private IStateModelId[] lomka$indexedStates;

    @Inject(method = "rebuildCache", at = @At("TAIL"))
    private void lomka$rebuildModelTable(CallbackInfo ci) {
        IStateModelId[] previous = this.lomka$indexedStates;
        if (previous != null) {
            for (int i = 0; i < previous.length; i++) {
                if (previous[i] != null) {
                    previous[i].lomka$setModelId(-1);
                }
            }
        }

        int size = this.bakedModels.size();
        if (size == 0) {
            this.lomka$modelsById = null;
            this.lomka$indexedStates = null;
            return;
        }

        BakedModel[] models = new BakedModel[size];
        IStateModelId[] states = new IStateModelId[size];
        int next = 0;
        for (Map.Entry<BlockState, BakedModel> entry : this.bakedModels.entrySet()) {
            BlockState key = entry.getKey();
            if (key instanceof IStateModelId) {
                IStateModelId indexed = (IStateModelId) key;
                indexed.lomka$setModelId(next);
                states[next] = indexed;
                models[next] = entry.getValue();
                next++;
            }
        }
        this.lomka$modelsById = next > 0 ? models : null;
        this.lomka$indexedStates = next > 0 ? states : null;
    }

    @Inject(method = "getModel", at = @At("HEAD"), cancellable = true)
    private void lomka$fastModelLookup(BlockState state, CallbackInfoReturnable<BakedModel> cir) {
        BakedModel[] models = this.lomka$modelsById;
        if (models != null && state instanceof IStateModelId) {
            int id = ((IStateModelId) state).lomka$getModelId();
            if (id >= 0 && id < models.length) {
                BakedModel model = models[id];
                cir.setReturnValue(model != null ? model : this.modelManager.getMissingModel());
            }
        }
    }
}
//$ end
