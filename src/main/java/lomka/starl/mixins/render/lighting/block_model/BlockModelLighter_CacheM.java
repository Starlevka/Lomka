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

package lomka.starl.mixins.render.lighting.block_model;

import lomka.starl.common.render.lighting.BlockLightCache;
import lomka.starl.common.render.lighting.IBlockLightCache;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockModelLighter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;

/** Backs {@link BlockModelLighter.Cache} with a flat 20x20x20 generation-stamped section cache. */
@Mixin(BlockModelLighter.Cache.class)
public abstract class BlockModelLighter_CacheM implements IBlockLightCache {

    @Unique private BlockLightCache lomka$flatCache;

    @Override
    @Unique
    public BlockLightCache lomka$flatCache() {
        BlockLightCache cache = this.lomka$flatCache;
        if (cache == null) {
            cache = new BlockLightCache();
            this.lomka$flatCache = cache;
        }
        return cache;
    }

    /**
     * @author Starlev
     * @reason Enables the generation-stamped flat light cache in O(1).
     */
    @Overwrite
    public void enable() {
        this.lomka$flatCache().enable();
    }

    /**
     * @author Starlev
     * @reason Disables the flat light cache and releases the level reference in O(1) without clearing hash maps.
     */
    @Overwrite
    public void disable() {
        this.lomka$flatCache().disable();
    }

    /**
     * @author Starlev
     * @reason Routes light coordinate lookups through the flat 20x20x20 section cache.
     */
    @Overwrite
    public int getLightCoords(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return this.lomka$flatCache().getLightCoords(state, level, pos);
    }

    /**
     * @author Starlev
     * @reason Routes shade brightness lookups through the flat 20x20x20 section cache.
     */
    @Overwrite
    public float getShadeBrightness(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return this.lomka$flatCache().getShadeBrightness(state, level, pos);
    }
}
