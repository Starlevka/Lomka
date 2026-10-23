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
package lomka.starl.mixins.net.minecraft.client.util;

import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import net.minecraft.client.util.SuffixArray;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/**
 * @author Starlev
 * Collects dense matches in ascending word order; sparse matches retain vanilla's collector.
 */
@Mixin(value = SuffixArray.class, priority = 1)
public abstract class MixinSuffixArraySearch<T> {

    @Shadow @Final private static boolean DEBUG_PRINT_COMPARISONS;
    @Shadow @Final protected List<T> list;
    @Shadow private IntList suffixToT;
    @Shadow @Final private static Logger LOGGER;

    // The bodies are replaced by the target methods; the declarations only exist for the call sites.
    @Shadow private int compare(String text, int index) { throw new UnsupportedOperationException(); }
    @Shadow private String getString(int index) { throw new UnsupportedOperationException(); }

    /**
     * @author Starlev
          * @reason Collects a dense match range through a bitmask over the matched words
     *         instead of a hash set, so the matches are gathered without the per-query set
     *         and its boxing, in the same ascending word order. The two binary searches,
     *         their comparison order and the diagnostic comparison log are vanilla's, and a
     *         sparse range keeps vanilla's collector.
     */
    @Overwrite
    public List<T> search(String query) {
        int suffixCount = this.suffixToT.size();
        int low = 0;
        int high = suffixCount;

        while (low < high) {
            int mid = low + (high - low) / 2;
            int comparison = this.compare(query, mid);
            if (DEBUG_PRINT_COMPARISONS) {
                LOGGER.debug("comparing lower \"{}\" with {} \"{}\": {}", query, mid, this.getString(mid), comparison);
            }
            if (comparison > 0) {
                low = mid + 1;
            } else {
                high = mid;
            }
        }

        if (low >= 0 && low < suffixCount) {
            int start = low;
            high = suffixCount;

            while (low < high) {
                int mid = low + (high - low) / 2;
                int comparison = this.compare(query, mid);
                if (DEBUG_PRINT_COMPARISONS) {
                    LOGGER.debug("comparing upper \"{}\" with {} \"{}\": {}", query, mid, this.getString(mid), comparison);
                }
                if (comparison >= 0) {
                    low = mid + 1;
                } else {
                    high = mid;
                }
            }

            int end = low;
            if (end - start >= Math.max(16, this.list.size() / 32)) {
                // Dense range: one bitmask over the matched words replaces the hash set.
                LinkedHashSet<T> values = new LinkedHashSet<>();
                long[] seen = new long[(int) (((long) this.list.size() + 63) >>> 6)];
                for (int i = start; i < end; i++) {
                    int word = this.suffixToT.getInt(i);
                    seen[word >>> 6] |= 1L << word;
                }
                for (int i = 0; i < seen.length; i++) {
                    long bits = seen[i];
                    while (bits != 0) {
                        values.add(this.list.get((i << 6) + Long.numberOfTrailingZeros(bits)));
                        bits &= bits - 1;
                    }
                }
                return new ArrayList<>(values);
            }

            // Sparse range: vanilla's collector.
            IntOpenHashSet matches = new IntOpenHashSet();
            for (int i = start; i < end; i++) {
                matches.add(this.suffixToT.getInt(i));
            }
            int[] words = matches.toIntArray();
            Arrays.sort(words);
            LinkedHashSet<T> result = new LinkedHashSet<>();
            for (int word : words) {
                result.add(this.list.get(word));
            }
            return new ArrayList<>(result);
        }

        return Collections.emptyList();
    }
}
//$ end
