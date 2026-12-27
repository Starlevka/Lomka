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
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BlockModelShapes;
//$ if >=1.12
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ModelManager;
//$ else
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.client.resources.model.ModelManager;
//$ end
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mirrors {@link BlockModelShapes#bakedModelStore} into a flat array indexed by per-state IDs. */
@Mixin(BlockModelShapes.class)
public abstract class BlockModelShapesM {

    @Shadow @Final private Map<IBlockState, IBakedModel> bakedModelStore;
    @Shadow @Final private ModelManager modelManager;

    @Unique private IBakedModel[] lomka$modelsById;
    @Unique private IStateModelId[] lomka$indexedStates;

    @Inject(method = "reloadModels", at = @At("TAIL"))
    private void lomka$rebuildModelTable(CallbackInfo ci) {
        IStateModelId[] previous = this.lomka$indexedStates;
        if (previous != null) {
            for (int i = 0; i < previous.length; i++) {
                if (previous[i] != null) {
                    previous[i].lomka$setModelId(-1);
                }
            }
        }

        int size = this.bakedModelStore.size();
        if (size == 0) {
            this.lomka$modelsById = null;
            this.lomka$indexedStates = null;
            return;
        }

        IBakedModel[] models = new IBakedModel[size];
        IStateModelId[] states = new IStateModelId[size];
        int next = 0;
        for (Map.Entry<IBlockState, IBakedModel> entry : this.bakedModelStore.entrySet()) {
            IBlockState key = entry.getKey();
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

    @Inject(method = "getModelForState", at = @At("HEAD"), cancellable = true)
    private void lomka$fastModelLookup(IBlockState state, CallbackInfoReturnable<IBakedModel> cir) {
        IBakedModel[] models = this.lomka$modelsById;
        if (models != null && state instanceof IStateModelId) {
            int id = ((IStateModelId) state).lomka$getModelId();
            if (id >= 0 && id < models.length) {
                IBakedModel model = models[id];
                cir.setReturnValue(model != null ? model : this.modelManager.getMissingModel());
            }
        }
    }
}
//$ end
