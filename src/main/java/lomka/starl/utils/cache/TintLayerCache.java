//? if >=1.18 {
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

package lomka.starl.utils.cache;

/** Bounded thread-confined layer entries keyed by the original vanilla CacheData. */
public final class TintLayerCache {

    private Object owner;
    private int   blockY;
    private int[] layer;
    private final Object[] otherOwners = new Object[3];
    private final int[]    otherYs     = new int[3];
    private final int[][]  otherLayers = new int[3][];

    public int[] find(Object owner, int blockY) {
        if (this.owner == owner) {
            return this.blockY == blockY ? this.layer : null;
        }
        for (int i = 0; i < this.otherOwners.length; i++) {
            if (this.otherOwners[i] == owner) {
                return this.otherYs[i] == blockY ? this.otherLayers[i] : null;
            }
        }
        return null;
    }

    public void store(Object owner, int blockY, int[] layer) {
        if (this.owner != owner) {
            for (int i = 0; i < this.otherOwners.length; i++) {
                if (this.otherOwners[i] == owner) {
                    this.otherYs[i] = blockY;
                    this.otherLayers[i] = layer;
                    return;
                }
            }
            System.arraycopy(this.otherOwners, 0, this.otherOwners, 1, 2);
            System.arraycopy(this.otherYs,     0, this.otherYs,     1, 2);
            System.arraycopy(this.otherLayers, 0, this.otherLayers, 1, 2);
            this.otherOwners[0] = this.owner;
            this.otherYs[0]     = this.blockY;
            this.otherLayers[0] = this.layer;
        }
        this.owner  = owner;
        this.blockY = blockY;
        this.layer  = layer;
    }

}
//?}
