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

package lomka.starl.mixins.net.minecraft.client.color.block;

import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import lomka.starl.utils.cache.TintLayerCache;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Reuses resolved tint layers in a bounded per-thread cache. The owning CacheData identity changes
 * when vanilla invalidates or evicts a chunk, so a cached layer cannot cross that boundary.
 * Vanilla retains ownership of the chunk map, layer map, locks and colour computation.
 */
@Mixin(targets = "net.minecraft.client.color.block.BlockTintCache$CacheData", priority = 999)
public abstract class MixinBlockTintCache {

    @Shadow @Final private Int2ObjectArrayMap<int[]> cache;
    @Shadow @Final private ReentrantReadWriteLock lock;

    @Unique
    private static final ThreadLocal<TintLayerCache> lomka$lastLayer = ThreadLocal.withInitial(TintLayerCache::new);

    @Shadow
    private int[] allocateLayer() {
        throw new AssertionError();
    }

    /**
     * @author Starlev
     * @reason Reuses a resolved layer without repeating the read lock and map lookup.
     *         Misses retain the original locked map and allocation path.
     */
    @Overwrite
    public int[] getLayer(int blockY) {
        TintLayerCache last = lomka$lastLayer.get();
        int[] cached = last.find(this, blockY);
        if (cached != null) {
            return cached;
        }

        int[] layer;
        this.lock.readLock().lock();
        try {
            layer = this.cache.get(blockY);
        } finally {
            this.lock.readLock().unlock();
        }

        if (layer == null) {
            this.lock.writeLock().lock();
            try {
                layer = this.cache.computeIfAbsent(blockY, ignored -> this.allocateLayer());
            } finally {
                this.lock.writeLock().unlock();
            }
        }

        last.store(this, blockY, layer);
        return layer;
    }
}
