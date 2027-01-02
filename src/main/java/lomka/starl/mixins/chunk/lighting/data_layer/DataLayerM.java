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

package lomka.starl.mixins.chunk.lighting.data_layer;

import net.minecraft.world.level.chunk.DataLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/** Preserves the homogeneous representation of exact vanilla light layers. */
@Mixin(DataLayer.class)
public abstract class DataLayerM {

    @Shadow protected byte[] data;
    @Shadow private int defaultValue;
    @Shadow public abstract byte[] getData();

    @Shadow
    private static int getByteIndex(int index) {
        throw new AssertionError();
    }

    @Shadow
    private static int getNibbleIndex(int index) {
        throw new AssertionError();
    }

    /**
     * @author Starlev
     * @reason Preserves the homogeneous representation of exact vanilla light layers.
     */
    @Overwrite
    private void set(int index, int value) {
        if (this.data == null && value == this.defaultValue
        && (value & ~15) == 0 && (index & ~4095) == 0
        && ((Object) this).getClass() == DataLayer.class) {
            return;
        }

        byte[] bytes = this.getData();
        int byteIndex = getByteIndex(index);
        int nibbleIndex = getNibbleIndex(index);
        int mask = ~(15 << 4 * nibbleIndex);
        int shiftedValue = (value & 15) << 4 * nibbleIndex;
        bytes[byteIndex] = (byte) (bytes[byteIndex] & mask | shiftedValue);
    }
}
