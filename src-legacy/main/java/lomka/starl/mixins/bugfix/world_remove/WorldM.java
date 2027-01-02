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

package lomka.starl.mixins.bugfix.world_remove;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.RandomAccess;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Avoids quadratic {@code ArrayList.removeAll(ArrayList)} and {@code HashSet}/{@code batchRemove}
 * overhead during {@link World#updateEntities()} using a stateless open-addressed {@code Object[]}
 * lookup table with a single-pass compaction loop and {@code equals}/{@code hashCode} parity.
 */
@Mixin(World.class)
public abstract class WorldM {

    private static final int LOMKA_MAX_TABLE_INPUT = 1 << 29;
    private static final int LOMKA_FALLBACK_HASH_THRESHOLD = 16;

    @Redirect(
        method = "updateEntities()V",
        at = @At(value = "INVOKE", target = "Ljava/util/List;removeAll(Ljava/util/Collection;)Z")
    )
    private boolean lomka$fastRemoveAll(List<?> target, Collection<?> toRemove) {
        if (toRemove.isEmpty() || target.isEmpty()) {
            return false;
        }
        int m = toRemove.size();
        if (!(target instanceof RandomAccess) || m > LOMKA_MAX_TABLE_INPUT) {
            return m < LOMKA_FALLBACK_HASH_THRESHOLD
                ? target.removeAll(toRemove)
                : target.removeAll(new HashSet<Object>(toRemove));
        }
        return lomka$removeOpenHash(target, toRemove, m);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean lomka$removeOpenHash(List target, Collection<?> toRemove, int m) {
        int cap = 16;
        int minCap = m << 1;
        while (cap < minCap) {
            cap <<= 1;
        }
        Object[] table = new Object[cap];
        int mask = cap - 1;
        boolean hasNull = false;
        if (toRemove instanceof RandomAccess && toRemove instanceof List) {
            List<?> remList = (List<?>) toRemove;
            for (int i = 0; i < m; i++) {
                if (lomka$insert(table, mask, remList.get(i))) {
                    hasNull = true;
                }
            }
        } else {
            for (Object o : toRemove) {
                if (lomka$insert(table, mask, o)) {
                    hasNull = true;
                }
            }
        }

        int n = target.size();
        int w = 0;
        for (int r = 0; r < n; r++) {
            Object e = target.get(r);
            if (!lomka$contains(table, mask, hasNull, e)) {
                if (w != r) {
                    target.set(w, e);
                }
                w++;
            }
        }
        if (w == n) {
            return false;
        }
        target.subList(w, n).clear();
        return true;
    }

    private static boolean lomka$insert(Object[] table, int mask, Object o) {
        if (o == null) {
            return true;
        }
        int h = o.hashCode();
        int slot = ((h ^ (h >>> 16)) * 0x7feb352d) & mask;
        while (true) {
            Object cur = table[slot];
            if (cur == null) {
                table[slot] = o;
                return false;
            }
            if (cur == o || cur.equals(o)) {
                return false;
            }
            slot = (slot + 1) & mask;
        }
    }

    private static boolean lomka$contains(Object[] table, int mask, boolean hasNull, Object e) {
        if (e == null) {
            return hasNull;
        }
        int h = e.hashCode();
        int slot = ((h ^ (h >>> 16)) * 0x7feb352d) & mask;
        while (true) {
            Object cur = table[slot];
            if (cur == null) {
                return false;
            }
            if (cur == e || cur.equals(e)) {
                return true;
            }
            slot = (slot + 1) & mask;
        }
    }
}
