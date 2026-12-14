//$ if >=1.12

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

package lomka.starl.mixins.collections.id_maps;

import java.util.Arrays;
import net.minecraft.util.IntIdentityHashBiMap;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Optimizes {@link IntIdentityHashBiMap} hashing, linear probing, in-place rehashing, and compact
 * {@code byId} array sizing.
 */
@Mixin(IntIdentityHashBiMap.class)
public abstract class IntIdentityHashBiMapM<K> {

    @Shadow
    private K[] values;

    @Shadow
    private int[] intKeys;

    @Shadow
    private K[] byId;

    @Shadow
    private int nextFreeIndex;

    @Shadow
    private int mapSize;

    // Keep byId sized to expected entries while values/intKeys use (expected / 0.8F).
    @ModifyVariable(
        method = "<init>(I)V",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/util/IntIdentityHashBiMap;intKeys:[I",
            opcode = Opcodes.PUTFIELD,
            shift = At.Shift.AFTER
        ),
        argsOnly = true
    )
    private static int lomka$compactByIdCapacity(int keyCap) {
        return keyCap <= 0 ? 0 : (keyCap * 4 + 4) / 5;
    }

    /**
     * @author Starlev
     * @reason Uses 32-bit unsigned Lemire multiply-shift instead of signed masking and remainder.
     */
    @Overwrite
    private int hashObject(K key) {
        int h = System.identityHashCode(key);
        h ^= h >>> 16;
        h *= 0x85ebca6b;
        h ^= h >>> 13;
        h *= 0xc2b2ae35;
        h ^= h >>> 16;
        long mixed = Integer.toUnsignedLong(h);
        return (int) ((mixed * (long) this.values.length) >>> 32);
    }

    /**
     * @author Starlev
     * @reason Hoists the key array reference and length locally across both linear-probing segments.
     */
    @Overwrite
    private int getIndex(K key, int start) {
        Object[] ks = this.values;
        int len = ks.length;
        for (int i = start; i < len; i++) {
            Object cur = ks[i];
            if (cur == key) {
                return i;
            }
            if (cur == null) {
                return -1;
            }
        }
        for (int i = 0; i < start; i++) {
            Object cur = ks[i];
            if (cur == key) {
                return i;
            }
            if (cur == null) {
                return -1;
            }
        }
        return -1;
    }

    /**
     * @author Starlev
     * @reason Hoists the key array reference and length locally when scanning for an empty probe slot.
     */
    @Overwrite
    private int findEmpty(int start) {
        Object[] ks = this.values;
        int len = ks.length;
        for (int i = start; i < len; i++) {
            if (ks[i] == null) {
                return i;
            }
        }
        for (int i = 0; i < start; i++) {
            if (ks[i] == null) {
                return i;
            }
        }
        throw new RuntimeException("Overflowed :(");
    }

    /**
     * @author Starlev
     * @reason Rehashes keys and values directly without rebuilding byId from scratch, keeping compact byId bounds.
     */
    @SuppressWarnings("unchecked")
    @Overwrite
    private void grow(int newCap) {
        K[] oldKeys = this.values;
        int[] oldValues = this.intKeys;
        K[] newKeys = (K[]) new Object[newCap];
        int[] newValues = new int[newCap];
        this.values = newKeys;
        this.intKeys = newValues;

        int targetByIdLen = Math.max(this.byId.length, Math.max(1, (int) ((float) newCap * 0.8F) + 1));
        int maxExistingId = -1;
        for (int i = 0; i < oldKeys.length; i++) {
            K key = oldKeys[i];
            if (key != null) {
                int id = oldValues[i];
                if (id > maxExistingId) {
                    maxExistingId = id;
                }
                int slot = this.findEmpty(this.hashObject(key));
                newKeys[slot] = key;
                newValues[slot] = id;
            }
        }

        int neededByIdLen = Math.max(targetByIdLen, maxExistingId + 1);
        if (this.byId.length < neededByIdLen) {
            this.byId = Arrays.copyOf(this.byId, neededByIdLen);
        }
    }

    /**
     * @author Starlev
     * @reason Expands compact byId arrays lazily when sparse or threshold-boundary IDs exceed initial compact bounds.
     */
    @Overwrite
    public void put(K key, int id) {
        int maxSize = Math.max(id, this.mapSize + 1);
        if ((float) maxSize >= (float) this.values.length * 0.8F) {
            int newCap = Math.max(2, this.values.length << 1);
            while (newCap < id) {
                newCap <<= 1;
            }
            this.grow(newCap);
        }
        if (id >= this.byId.length) {
            int grownById = Math.max(id + 1, Math.min(this.values.length, Math.max(4, this.byId.length + (this.byId.length >> 1))));
            this.byId = Arrays.copyOf(this.byId, grownById);
        }
        int slot = this.findEmpty(this.hashObject(key));
        this.values[slot] = key;
        this.intKeys[slot] = id;
        this.byId[id] = key;
        this.mapSize++;
        if (id == this.nextFreeIndex) {
            this.nextFreeIndex++;
        }
    }
}
//$ end
