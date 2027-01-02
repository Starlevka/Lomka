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

package lomka.starl.mixins.math.random;

import net.minecraft.util.random.Weighted;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Arrays;
import java.util.List;

/** Uses flat O(1) lookup for totalWeight <= 256, prefix sums for large uniform selectors, and vanilla scan otherwise. */
@Mixin(targets = "net.minecraft.util.random.WeightedList$Compact")
public abstract class WeightedListM {

    @Unique private static final int lomka$flatThreshold = 256;
    @Unique private static final int lomka$binaryThreshold = 64;
    @Unique private static final int lomka$minimumExpectedScan = 32;
    @Unique private Object[] lomka$flat;
    @Unique private int[] lomka$cumul;

    @Shadow @Final private Weighted<?>[] entries;

    /* The target assigns its final entries before this constructor return. */
    @Inject(method = "<init>", at = @At("RETURN"))
    private void lomka$buildTables(List<Weighted<?>> list, CallbackInfo ci) {
        this.lomka$flat = null;
        this.lomka$cumul = null;
        Weighted<?>[] entries = this.entries;
        int n = entries.length;
        if (n < 2) {
            return;
        }
        long running = 0L;
        long scanWork = 0L;
        for (int i = 0; i < n; i++) {
            int weight = entries[i].weight();
            if (weight < 0) {
                return;
            }
            running += weight;
            if (running > Integer.MAX_VALUE) {
                return;
            }
            scanWork += (long) weight * (i + 1L);
        }
        if (running == 0L) {
            return;
        }
        if (running <= lomka$flatThreshold) {
            Object[] flat = new Object[(int) running];
            int idx = 0;
            for (int i = 0; i < n; i++) {
                Weighted<?> entry = entries[i];
                int weight = entry.weight();
                if (weight > 0) {
                    int end = idx + weight;
                    Arrays.fill(flat, idx, end, entry.value());
                    idx = end;
                }
            }
            this.lomka$flat = flat;
            return;
        }
        if (n < lomka$binaryThreshold || scanWork < running * lomka$minimumExpectedScan) {
            return;
        }
        int[] cumul = new int[n];
        int acc = 0;
        for (int i = 0; i < n; i++) {
            acc += entries[i].weight();
            cumul[i] = acc;
        }
        this.lomka$cumul = cumul;
    }

    /**
     * @author Starlev
     * @reason Serves totalWeight <= 256 in O(1) via flat lookup, uses prefix-sum binary search for large uniform selectors, and retains vanilla scan otherwise.
     */
    @Overwrite
    public Object get(int selection) {
        Object[] flat = this.lomka$flat;
        if (flat != null) {
            return selection >= 0 && selection < flat.length ? flat[selection] : this.lomka$linearScan(selection);
        }
        int[] cumul = this.lomka$cumul;
        if (cumul == null || selection < 0 || selection >= cumul[cumul.length - 1]) {
            return this.lomka$linearScan(selection);
        }
        if (selection < cumul[0]) {
            return this.entries[0].value();
        }
        int lo = 1;
        int remaining = cumul.length - 1;
        while (remaining > 1) {
            int half = remaining >>> 1;
            lo += cumul[lo + half - 1] <= selection ? half : 0;
            remaining -= half;
        }
        return this.entries[lo].value();
    }

    @Unique
    private Object lomka$linearScan(int selection) {
        Weighted<?>[] entries = this.entries;
        for (int i = 0; i < entries.length; ++i) {
            Weighted<?> entry = entries[i];
            selection -= entry.weight();
            if (selection < 0) {
                return entry.value();
            }
        }
        throw new IllegalStateException("" + selection + " exceeded total weight");
    }
}
