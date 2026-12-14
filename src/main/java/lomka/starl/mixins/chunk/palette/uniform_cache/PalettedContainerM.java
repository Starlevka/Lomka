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

package lomka.starl.mixins.chunk.palette.uniform_cache;

import lomka.starl.common.chunk.IPalettedContainer;
import lomka.starl.common.chunk.UniformPaletteCache;
import net.minecraft.world.level.chunk.PalettedContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PalettedContainer.class)
public abstract class PalettedContainerM<T> implements IPalettedContainer {

    @Shadow private volatile PalettedContainer.Data<T> data;

    /*
     * Uniform-section cache: one immutable (Data, value) holder behind a single volatile
     * reference, so the pair is published atomically. A plain value field next to a volatile Data
     * field is NOT equivalent - two concurrent fillers can interleave and leave the Data
     * reference paired with another section's value, which would hand back a wrong block. The
     * holder is allocated on uniform cache misses rather than on every block lookup.
     *
     * Only the section-level Heightmap probe uses this cache. Ordinary block reads retain
     * vanilla get(), so heterogeneous sections pay no extra cache checks per block.
     *
     * Outside read(), a uniform section cannot change value under a stable Data:
     * ZeroBitStorage#set/getAndSet are validated no-ops that require value 0, so any real change
     * overflows the palette and routes through PaletteResize#onResize, which installs a fresh
     * Data. The one exception is read(), whose createOrReuseData returns the *same* Data when
     * the incoming bit count maps to the current Configuration and then overwrites palette and
     * raw storage in place. Each read boundary therefore advances an identity generation,
     * which is included in every cache entry. A delayed filler from an earlier generation
     * can publish its entry, but subsequent readers reject it. The final boundary runs
     * before release() on both normal and exceptional exits. onResize stays as a second guard.
     * The set/getAndSet/getAndSetUnchecked hooks this mixin used to carry were provably
     * redundant (zero-bit storage cannot be written) and cost an injected call per block write.
     */
    @Unique private static final java.util.concurrent.atomic.AtomicLong lomka$GENERATION_SEQ = new java.util.concurrent.atomic.AtomicLong();
    @Unique private volatile UniformPaletteCache<T> lomka$uniform;
    @Unique private volatile long lomka$uniformGeneration;

    @Unique
    private void lomka$invalidateUniform() {
        this.lomka$uniformGeneration = lomka$GENERATION_SEQ.incrementAndGet();
        this.lomka$uniform = null;
    }

    @Inject(method = "read", at = @At("HEAD"))
    private void lomka$invalidateBeforeRead(CallbackInfo ci) {
        this.lomka$invalidateUniform();
    }

    @Inject(method = "read", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/PalettedContainer;release()V"))
    private void lomka$invalidateAfterRead(CallbackInfo ci) {
        this.lomka$invalidateUniform();
    }

    @Inject(method = "onResize", at = @At("HEAD"))
    private void lomka$invalidateBeforeResize(CallbackInfoReturnable<Integer> cir) {
        this.lomka$invalidateUniform();
    }

    @Override
    @Unique
    public Object lomka$uniformValue() {
        long generation = this.lomka$uniformGeneration;
        PalettedContainer.Data<T> d = this.data;
        UniformPaletteCache<T> cached = this.lomka$uniform;

        if (cached != null && cached.generation() == generation && cached.data() == d) {
            return cached.value();
        }

        if (d.storage().getBits() != 0 || d.palette().getSize() != 1) {
            return null;
        }

        T value = d.palette().valueFor(0);
        this.lomka$uniform = new UniformPaletteCache<>(d, value, generation);

        return value;
    }

}
