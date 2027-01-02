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

package lomka.starl.mixins.world.heightmap.priming;

import lomka.starl.common.world.heightmap.IPalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(PalettedContainer.class)
public abstract class PalettedContainerM<T> implements IPalettedContainer {

    @Shadow private volatile PalettedContainer.Data<T> data;

    /*
     * Direct uniform-section probe for Heightmap priming: avoids extra volatile cache fields,
     * a global AtomicLong, record allocations, and read()/onResize() hooks because zero-bit
     * storage and SingleValuePalette already expose bits/size/value via direct field loads.
     */
    @Override
    @Unique
    public Object lomka$uniformValue() {
        PalettedContainer.Data<T> d = this.data;
        if (d.storage().getBits() != 0 || d.palette().getSize() != 1) {
            return null;
        }
        return d.palette().valueFor(0);
    }

}
