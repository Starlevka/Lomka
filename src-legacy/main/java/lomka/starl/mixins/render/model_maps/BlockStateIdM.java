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

import lomka.starl.common.render.model.IStateModelId;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stores a dense client-side model table index on stock block-state implementations. */
//$ if >=1.12
@Mixin(targets = "net.minecraft.block.state.BlockStateContainer$StateImplementation")
//$ else
@Mixin(targets = "net.minecraft.block.state.BlockState$StateImplementation")
//$ end
public abstract class BlockStateIdM implements IStateModelId {

    @Unique private int lomka$modelId;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void lomka$initModelId(CallbackInfo ci) {
        this.lomka$modelId = -1;
    }

    @Override
    @Unique
    public int lomka$getModelId() {
        return this.lomka$modelId;
    }

    @Override
    @Unique
    public void lomka$setModelId(int id) {
        this.lomka$modelId = id;
    }
}
//$ end
