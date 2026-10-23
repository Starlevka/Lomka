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

package lomka.starl.mixins.net.minecraft.client.renderer.block.model.multipart;

import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
//? if >=26.1 {
/*import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.multipart.MultiPartModel;
*///?} else {
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.block.model.multipart.MultiPartModel;
//?}
//? if neoforge {
/*import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
*///?}
import net.minecraft.util.RandomSource;
//? if neoforge && >=26.1 {
/*import net.minecraft.client.renderer.block.BlockAndTintGetter;
*///?} else if neoforge {
/*import net.minecraft.world.level.BlockAndTintGetter;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Preserves vanilla selection and seed setup while specializing its immutable-list walk. */
@Mixin(value = MultiPartModel.class, priority = 999)
public abstract class MixinMultiPartModel {

    /**
     * Walks known immutable selections directly and returns an empty iterator to the
     * original loop. Foreign list implementations retain their original iterator.
     */
    @WrapOperation(
        method = "collectParts",
        at = @At(value = "INVOKE", target = "Ljava/util/List;iterator()Ljava/util/Iterator;")
    )
    private Iterator<BlockStateModel> lomka$collectParts(
        List<BlockStateModel> models,
        Operation<Iterator<BlockStateModel>> original,
        //? if neoforge {
        /*@Local(argsOnly = true) BlockAndTintGetter level,
        @Local(argsOnly = true) BlockPos pos,
        @Local(argsOnly = true) BlockState state,
        *///?}
        @Local(argsOnly = true) RandomSource random,
        @Local(argsOnly = true) List output,
        @Local(ordinal = 0) long seed
    ) {
        if (!(models instanceof ImmutableList<?>)) {
            return original.call(models);
        }

        for (int i = 0, size = models.size(); i < size; i++) {
            random.setSeed(seed);
            //? if neoforge {
            /*models.get(i).collectParts(level, pos, state, random, output);
            *///?} else {
            models.get(i).collectParts(random, output);
            //?}
        }
        return Collections.emptyIterator();
    }
}
