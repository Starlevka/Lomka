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

package lomka.starl.mixins.render.lighting.block_tint;

import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import lomka.starl.common.render.TintLayerCache;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Reuses resolved tint layers in a lock-free 2-slot cache on {@code CacheData}. */
@Mixin(targets = "net.minecraft.client.color.block.BlockTintCache$CacheData", priority = 999)
public abstract class BlockTintCacheM {

    @Shadow @Final private Int2ObjectArrayMap<int[]> cache;
    @Shadow @Final private ReentrantReadWriteLock lock;

    @Unique private volatile TintLayerCache lomka$last0;
    @Unique private volatile TintLayerCache lomka$last1;

    @Shadow
    private int[] allocateLayer() {
        throw new AssertionError();
    }

    /**
     * @author Starlev
     * @reason Serves repeated tint-layer lookups lock-free from a 2-slot per-chunk cache without ThreadLocal or WeakReference overhead.
     */
    @Overwrite
    public int[] getLayer(int blockY) {
        TintLayerCache e0 = this.lomka$last0;
        if (e0 != null && e0.blockY == blockY) {
            return e0.layer;
        }
        TintLayerCache e1 = this.lomka$last1;
        if (e1 != null && e1.blockY == blockY) {
            return e1.layer;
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

        this.lomka$last1 = e0;
        this.lomka$last0 = new TintLayerCache(blockY, layer);
        return layer;
    }
}
