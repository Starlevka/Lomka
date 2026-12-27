//$ if >=1.9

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
 * Clean-room compiled lookup table for legacy {@code ItemOverrideList} / {@code ItemOverrides}:
 * dominance-pruned binary search for single-property lists, a bounded direct-mapped cache for
 * large multi-property lists, and flat lazy-evaluated arrays for small multi-property lists.
 */
public final class CompiledItemOverrides {

    public static final int MODE_SKIP = 0;
    public static final int MODE_SINGLE = 1;
    public static final int MODE_CACHED = 2;
    public static final int MODE_FLAT = 3;

    public static final Object NO_MATCH = new Object();
    public static final CompiledItemOverrides SKIP = new CompiledItemOverrides(MODE_SKIP);

    private static final int CACHE_SIZE = 256;
    private static final int CACHE_MASK = CACHE_SIZE - 1;
    private static final int MIN_CACHE_OVERRIDES = 8;
    private static final int MAX_PROPERTIES = 64;

    private static final ThreadLocal<float[]> SCRATCH = new ThreadLocal<float[]>() {
        @Override
        protected float[] initialValue() {
            return new float[8];
        }
    };

    public final int mode;
    public final Object[] properties;

    private final float[] singleThresholdsDesc;
    private final Object[] singleModels;
    private final Object singleFirstModel;

    public final int[] flatPropIdx;
    public final float[] flatThresholds;
    public final int[] overrideOffsets;
    public final Object[] overrideModels;

    private final float[][] sortedPropThresholds;
    private final int[] bucketShifts;
    private final CacheEntry[] cache;

    private CompiledItemOverrides(int mode) {
        this.mode = mode;
        this.properties = null;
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
            Object[] properties,
            float[] singleThresholdsDesc,
            Object[] singleModels,
            Object singleFirstModel) {
        this.mode = MODE_SINGLE;
        this.properties = properties;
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
            int mode,
            Object[] properties,
            int[] flatPropIdx,
            float[] flatThresholds,
            int[] overrideOffsets,
            Object[] overrideModels,
            float[][] sortedPropThresholds,
            int[] bucketShifts) {
        this.mode = mode;
        this.properties = properties;
        this.singleThresholdsDesc = null;
        this.singleModels = null;
        this.singleFirstModel = null;
        this.flatPropIdx = flatPropIdx;
        this.flatThresholds = flatThresholds;
        this.overrideOffsets = overrideOffsets;
        this.overrideModels = overrideModels;
        this.sortedPropThresholds = sortedPropThresholds;
        this.bucketShifts = bucketShifts;
        this.cache = mode == MODE_CACHED ? new CacheEntry[CACHE_SIZE] : null;
    }

    public static CompiledItemOverrides compile(
            Object[] properties,
            int[] flatPropIdx,
            float[] flatThresholds,
            int[] overrideOffsets,
            Object[] overrideModels) {
        int propCount = properties.length;
        int overrideCount = overrideModels.length;
        if (overrideCount == 0 || propCount > MAX_PROPERTIES) {
            return SKIP;
        }
        if (propCount == 0) {
            return new CompiledItemOverrides(
                    MODE_FLAT, properties, flatPropIdx, flatThresholds, overrideOffsets, overrideModels, null, null);
        }

        boolean hasNaN = false;
        for (int i = 0; i < flatThresholds.length; i++) {
            if (Float.isNaN(flatThresholds[i])) {
                hasNaN = true;
                break;
            }
        }

        if (!hasNaN && propCount == 1 && allSingleMatcher(overrideOffsets, overrideCount)) {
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
                    properties,
                    Arrays.copyOf(tmpT, k),
                    Arrays.copyOf(tmpM, k),
                    overrideModels[0]);
        }

        if (!hasNaN && overrideCount >= MIN_CACHE_OVERRIDES) {
            float[][] sorted = new float[propCount][];
            int[] shifts = new int[propCount];
            int bitPos = 0;
            boolean fits = true;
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
                int states = u + 3; // 0 = missing getter, 1..u+1 = threshold buckets, u+2 = NaN
                int bits = 32 - Integer.numberOfLeadingZeros(states - 1);
                shifts[p] = bitPos;
                bitPos += bits;
                if (bitPos > 64) {
                    fits = false;
                    break;
                }
            }
            if (fits) {
                return new CompiledItemOverrides(
                        MODE_CACHED, properties, flatPropIdx, flatThresholds, overrideOffsets, overrideModels, sorted, shifts);
            }
        }

        return new CompiledItemOverrides(
                MODE_FLAT, properties, flatPropIdx, flatThresholds, overrideOffsets, overrideModels, null, null);
    }

    private static boolean allSingleMatcher(int[] offsets, int overrideCount) {
        for (int i = 0; i < overrideCount; i++) {
            if (offsets[i + 1] - offsets[i] != 1) {
                return false;
            }
        }
        return true;
    }

    public static float[] acquireScratch(int minLen) {
        float[] buf = SCRATCH.get();
        if (buf.length < minLen) {
            buf = new float[minLen];
            SCRATCH.set(buf);
        }
        return buf;
    }

    public Object lookupSingle(float value, boolean missing) {
        if (missing) {
            return NO_MATCH;
        }
        if (Float.isNaN(value)) {
            return this.singleFirstModel;
        }
        float[] ts = this.singleThresholdsDesc;
        int hi = ts.length - 1;
        if (value < ts[hi]) {
            return NO_MATCH;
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

    public Object lookupCached(float[] values, long missingMask, int propCount) {
        long key = 0L;
        float[][] sorted = this.sortedPropThresholds;
        int[] shifts = this.bucketShifts;
        for (int p = 0; p < propCount; p++) {
            int bucket = (missingMask & (1L << p)) != 0L ? 0 : 1 + bucketOf(sorted[p], values[p]);
            key |= ((long) bucket) << shifts[p];
        }
        long h = key * 0x9E3779B97F4A7C15L;
        int slot = (int) ((h ^ (h >>> 32)) >>> 24) & CACHE_MASK;
        CacheEntry entry = this.cache[slot];
        if (entry != null && entry.key == key) {
            return entry.result;
        }

        Object res = NO_MATCH;
        int overrideCount = this.overrideModels.length;
        int[] offsets = this.overrideOffsets;
        int[] pIdx = this.flatPropIdx;
        float[] thr = this.flatThresholds;
        for (int i = 0; i < overrideCount; i++) {
            int start = offsets[i];
            int end = offsets[i + 1];
            boolean ok = true;
            for (int j = start; j < end; j++) {
                int p = pIdx[j];
                if ((missingMask & (1L << p)) != 0L || values[p] < thr[j]) {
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
//$ end
