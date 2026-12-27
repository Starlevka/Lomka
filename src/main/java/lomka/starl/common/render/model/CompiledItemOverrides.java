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

package lomka.starl.common.render.model;

import java.util.Arrays;

/**
 * Clean-room compiled lookup table for {@code ItemOverrides}: uses dominance-pruned descending
 * binary search for single-property lists and a bounded direct-mapped {@code long}-keyed cache
 * for large multi-property lists.
 */
public final class CompiledItemOverrides {

    public static final Object SELF = new Object();
    public static final CompiledItemOverrides SKIP = new CompiledItemOverrides();

    private static final int CACHE_SIZE = 256;
    private static final int CACHE_MASK = CACHE_SIZE - 1;
    private static final int MIN_CACHE_OVERRIDES = 8;
    private static final int MAX_PROPERTIES = 64;

    private static final ThreadLocal<float[]> SCRATCH = ThreadLocal.withInitial(() -> new float[8]);

    private final boolean singleProp;
    private final int singlePropIdx;
    private final float[] singleThresholdsDesc;
    private final Object[] singleModels;
    private final Object singleFirstModel;

    private final int[] flatPropIdx;
    private final float[] flatThresholds;
    private final int[] overrideOffsets;
    private final Object[] overrideModels;

    private final float[][] sortedPropThresholds;
    private final int[] bucketShifts;
    private final CacheEntry[] cache;

    private CompiledItemOverrides() {
        this.singleProp = false;
        this.singlePropIdx = 0;
        this.singleThresholdsDesc = null;
        this.singleModels = null;
        this.singleFirstModel = null;
        this.flatPropIdx = null;
        this.flatThresholds = null;
        this.overrideOffsets = null;
        this.overrideModels = null;
        this.sortedPropThresholds = null;
        this.bucketShifts = null;
        this.cache = null;
    }

    private CompiledItemOverrides(
            int singlePropIdx,
            float[] singleThresholdsDesc,
            Object[] singleModels,
            Object singleFirstModel) {
        this.singleProp = true;
        this.singlePropIdx = singlePropIdx;
        this.singleThresholdsDesc = singleThresholdsDesc;
        this.singleModels = singleModels;
        this.singleFirstModel = singleFirstModel;
        this.flatPropIdx = null;
        this.flatThresholds = null;
        this.overrideOffsets = null;
        this.overrideModels = null;
        this.sortedPropThresholds = null;
        this.bucketShifts = null;
        this.cache = null;
    }

    private CompiledItemOverrides(
            int[] flatPropIdx,
            float[] flatThresholds,
            int[] overrideOffsets,
            Object[] overrideModels,
            float[][] sortedPropThresholds,
            int[] bucketShifts) {
        this.singleProp = false;
        this.singlePropIdx = 0;
        this.singleThresholdsDesc = null;
        this.singleModels = null;
        this.singleFirstModel = null;
        this.flatPropIdx = flatPropIdx;
        this.flatThresholds = flatThresholds;
        this.overrideOffsets = overrideOffsets;
        this.overrideModels = overrideModels;
        this.sortedPropThresholds = sortedPropThresholds;
        this.bucketShifts = bucketShifts;
        this.cache = new CacheEntry[CACHE_SIZE];
    }

    public static CompiledItemOverrides compile(
            int propCount,
            int[] flatPropIdx,
            float[] flatThresholds,
            int[] overrideOffsets,
            Object[] overrideModels) {
        int overrideCount = overrideModels.length;
        if (overrideCount == 0 || propCount == 0 || propCount > MAX_PROPERTIES) {
            return SKIP;
        }
        for (float t : flatThresholds) {
            if (Float.isNaN(t)) {
                return SKIP;
            }
        }

        if (propCount == 1 && allSingleMatcher(overrideOffsets, overrideCount)) {
            int singleIdx = flatPropIdx[0];
            float[] tmpT = new float[overrideCount];
            Object[] tmpM = new Object[overrideCount];
            int k = 0;
            float minSeen = Float.POSITIVE_INFINITY;
            for (int i = 0; i < overrideCount; i++) {
                float t = flatThresholds[overrideOffsets[i]];
                if (k == 0 || t < minSeen) {
                    minSeen = t;
                    tmpT[k] = t;
                    tmpM[k] = overrideModels[i];
                    k++;
                }
            }
            return new CompiledItemOverrides(
                    singleIdx,
                    Arrays.copyOf(tmpT, k),
                    Arrays.copyOf(tmpM, k),
                    overrideModels[0]);
        }

        if (overrideCount < MIN_CACHE_OVERRIDES) {
            return SKIP;
        }

        float[][] sorted = new float[propCount][];
        int[] shifts = new int[propCount];
        int bitPos = 0;
        float[] buf = new float[flatThresholds.length];
        for (int p = 0; p < propCount; p++) {
            int cnt = 0;
            for (int j = 0; j < flatPropIdx.length; j++) {
                if (flatPropIdx[j] == p) {
                    buf[cnt++] = flatThresholds[j];
                }
            }
            if (cnt > 1) {
                Arrays.sort(buf, 0, cnt);
            }
            int u = 0;
            for (int i = 0; i < cnt; i++) {
                if (u == 0 || buf[i] > buf[u - 1]) {
                    buf[u++] = buf[i];
                }
            }
            sorted[p] = Arrays.copyOf(buf, u);
            int states = u + 2; // 0..u threshold buckets plus NaN
            int bits = 32 - Integer.numberOfLeadingZeros(states - 1);
            shifts[p] = bitPos;
            bitPos += bits;
            if (bitPos > 64) {
                return SKIP;
            }
        }

        return new CompiledItemOverrides(
                flatPropIdx,
                flatThresholds,
                overrideOffsets,
                overrideModels,
                sorted,
                shifts);
    }

    private static boolean allSingleMatcher(int[] offsets, int overrideCount) {
        for (int i = 0; i < overrideCount; i++) {
            if (offsets[i + 1] - offsets[i] != 1) {
                return false;
            }
        }
        return true;
    }

    public boolean isSingleProp() {
        return this.singleProp;
    }

    public int singlePropIndex() {
        return this.singlePropIdx;
    }

    public Object lookupSingle(float value) {
        if (Float.isNaN(value)) {
            return this.singleFirstModel;
        }
        float[] ts = this.singleThresholdsDesc;
        int hi = ts.length - 1;
        if (value < ts[hi]) {
            return SELF;
        }
        int lo = 0;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (value >= ts[mid]) {
                hi = mid;
            } else {
                lo = mid + 1;
            }
        }
        return this.singleModels[lo];
    }

    public static float[] acquireScratch(int minLen) {
        float[] buf = SCRATCH.get();
        if (buf.length < minLen) {
            buf = new float[minLen];
            SCRATCH.set(buf);
        }
        return buf;
    }

    public Object lookupCached(float[] values, int propCount) {
        long key = 0L;
        float[][] sorted = this.sortedPropThresholds;
        int[] shifts = this.bucketShifts;
        for (int p = 0; p < propCount; p++) {
            key |= ((long) bucketOf(sorted[p], values[p])) << shifts[p];
        }
        long h = key * 0x9E3779B97F4A7C15L;
        int slot = (int) ((h ^ (h >>> 32)) >>> 24) & CACHE_MASK;
        CacheEntry entry = this.cache[slot];
        if (entry != null && entry.key == key) {
            return entry.result;
        }

        Object res = SELF;
        int overrideCount = this.overrideModels.length;
        int[] offsets = this.overrideOffsets;
        int[] pIdx = this.flatPropIdx;
        float[] thr = this.flatThresholds;
        for (int i = 0; i < overrideCount; i++) {
            int start = offsets[i];
            int end = offsets[i + 1];
            boolean ok = true;
            for (int j = start; j < end; j++) {
                if (values[pIdx[j]] < thr[j]) {
                    ok = false;
                    break;
                }
            }
            if (ok) {
                res = this.overrideModels[i];
                break;
            }
        }
        this.cache[slot] = new CacheEntry(key, res);
        return res;
    }

    private static int bucketOf(float[] sorted, float v) {
        if (Float.isNaN(v)) {
            return sorted.length + 1;
        }
        int lo = 0;
        int hi = sorted.length;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (sorted[mid] <= v) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    private static final class CacheEntry {
        final long key;
        final Object result;

        CacheEntry(long key, Object result) {
            this.key = key;
            this.result = result;
        }
    }
}
