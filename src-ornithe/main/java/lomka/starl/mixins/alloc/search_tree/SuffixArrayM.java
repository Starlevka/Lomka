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

//$ if >=1.12
package lomka.starl.mixins.alloc.search_tree;

import it.unimi.dsi.fastutil.Arrays;
import it.unimi.dsi.fastutil.ints.IntComparator;
import it.unimi.dsi.fastutil.ints.IntList;
import lomka.starl.common.alloc.search_tree.PackedIntList;
import lomka.starl.common.alloc.search_tree.AdaptiveIntList;
import lomka.starl.common.alloc.search_tree.TerminatedPackedIntList;
import net.minecraft.client.search.SuffixArray;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/**
 * @author Starlev
 * Packs rank pairs while retaining vanilla's sort and equal-key permutation.
 */
@Mixin(SuffixArray.class)
public abstract class SuffixArrayM {

    @Mutable @Shadow @Final private IntList chars;
    
    @Shadow @Final private static boolean DEBUG_ARRAY;
    @Shadow @Final private IntList wordStart;

    @Shadow private IntList suffixToValue;
    @Shadow private IntList offsets;
    @Shadow private int maxStringLength;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void lomka$packIndex(CallbackInfo ci) {
        this.chars         = new TerminatedPackedIntList();
        this.suffixToValue = new PackedIntList();
        this.offsets       = new AdaptiveIntList();
    }

    /**
     * @author Starlev
     * @reason Builds the suffix ranks from packed 64-bit rank pairs and sorts them with
     *         the vanilla fastutil quicksort, comparator and swapper, so the index keeps
     *         vanilla's suffix order and its equal-key permutation. The doubling loop
     *         bounds, the short-input behaviour and the debug array flag are unchanged.
     *         Trims unused capacity from the numerical lists after the permutation.
     */
    @Overwrite
    public void generate() {
        if (DEBUG_ARRAY) return;

        int size     = this.chars.size();
        int[] ranks  = this.chars.toIntArray();
        int[] order  = new int[size];
        long[] pairs = new long[size];

        for (int step = 1; step * 2 < Math.min(size, this.maxStringLength); step *= 2) {
            for (int i = 0; i < size; i++) {
                // The high half stays signed; bias the low half to preserve signed pair order.
                int right = i + step < size ? ranks[i + step] : -2;
                pairs[i] = ((long) ranks[i] << 32) | ((right ^ Integer.MIN_VALUE) & 0xffffffffL);
                order[i] = i;
            }
            Arrays.quickSort(0, size, new IntComparator() {
                @Override
                public int compare(int a, int b) {
                    return Long.compare(pairs[a], pairs[b]);
                }

                @Override
                public int compare(Integer a, Integer b) {
                    return this.compare(a.intValue(), b.intValue());
                }
            }, (a, b) -> {
                if (a != b) {
                    long pair = pairs[a];
                    pairs[a]  = pairs[b];
                    pairs[b]  = pair;
                    int index = order[a];
                    order[a]  = order[b];
                    order[b]  = index;
                }
            });
            for (int i = 0; i < size; i++) {
                ranks[order[i]] = i > 0 && pairs[i] == pairs[i - 1] ? ranks[order[i - 1]] : i;
            }
        }

        IntList oldWords   = this.suffixToValue;
        IntList oldOffsets = this.offsets;
        this.suffixToValue = PackedIntList.like(oldWords);
        this.offsets       = PackedIntList.like(oldOffsets);
        for (int index : order) {
            this.suffixToValue.add(oldWords.getInt(index));
            this.offsets.add(oldOffsets.getInt(index));
        }

        PackedIntList.trim(this.chars);
        PackedIntList.trim(this.suffixToValue);
        PackedIntList.trim(this.offsets);
        PackedIntList.trim(this.wordStart);
    }
}
//$ end
