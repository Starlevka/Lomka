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

package lomka.starl.mixins.net.minecraft.world.level.block.state;

import lomka.starl.mixins.accessor.InvokerBlockBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(targets = "net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase")
public abstract class MixinBlockStateBase {

    //? if <1.19 {
    /*@Shadow protected BlockBehaviour.BlockStateBase.@Nullable Cache cache;
    *///?} else {
    @Shadow private BlockBehaviour.BlockStateBase.@Nullable Cache cache;
    //?}

    //? if >=1.20 {
    @Shadow private @Nullable FluidState fluidState;
    //?} else {
    /*@Shadow public abstract FluidState getFluidState();
    *///?}

    @Shadow public    abstract Block      getBlock();
    @Shadow protected abstract BlockState asState();

    /**
     * @author Starlev
     * @reason Reuses vanilla's per-state shape only for its exact empty-context singleton,
     *         matching the context used to build the cache and the two-argument overload.
     *         A null entity does not identify an empty context: placement, position and modded
     *         contexts can still change collision behavior. They retain block dispatch, as does
     *         the separate fluid-collision empty context. Fluid-bearing states also dispatch.
     */
    @Overwrite
    public VoxelShape getCollisionShape(BlockGetter level, BlockPos pos, CollisionContext context) {
        if (this.cache != null && context == CollisionContext.empty()
                //? if >=1.20 {
                && this.fluidState.isEmpty()
                //?} else {
                /*&& this.getFluidState().isEmpty()
                *///?}
        ) {
            return this.cache.collisionShape;
        }
        return ((InvokerBlockBehaviour) (Object) this.getBlock()).invokeGetCollisionShape(this.asState(), level, pos, context);
    }
}
